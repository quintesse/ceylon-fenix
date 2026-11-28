package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.AccessFlag;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedOrderingRuntime;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.Reference;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.descriptor;
import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;

/** Shared symbols for checked families that publish into one mixed source tree. */
final class CheckedRuntimeAllocation {
    enum Writer { ORDERING, NUMERIC, SUMMARY, KEYS, CONTAINERS, TYPE_PARAMETERS, ITEMS, APPLIED_INTERFACE, APPLIED_CLASS, OPEN_NOMINAL, SHARED }
    private record Owner(Writer writer, CheckedDeclarationGraph.Site site, String binary, String source) {}
    record Contribution(CheckedDeclarationGraph.Site site, Node syntax, Declaration declaration, Slot slot, String role,
                        List<CheckedDeclarationGraph.Edge> signature, List<CheckedDeclarationGraph.Edge> expressions) {}
    record ContributionCall(CheckedDeclarationGraph.Site site, Node syntax, Declaration declaration,
                            Reference reference, Slot from, Slot target, Opcode opcode, Slot provider) {}
    private record Erasure(String owner, String name, String inputs) {}
    record Invocation(Slot slot, Opcode opcode, Slot provider) {
        Invocation(Slot slot, Opcode opcode) { this(slot, opcode, slot); }
    }
    private record Dispatch(CheckedDeclarationGraph.Site source, Node syntax, Declaration declaration,
                            Reference reference, Slot from, Invocation target, Slot provider, Module module) {}
    record Companion(Slot accessor, Slot constructor) {
        String simpleName() {
            var owner = constructor.owner();
            return owner.substring(owner.lastIndexOf('.') + 1);
        }
    }
    record DefaultArgument(Slot supplier, Slot forwarder, Slot overload) {}

    private final CheckedDeclarationGraph graph;
    private final Map<Declaration, Owner> owners = new IdentityHashMap<>();
    private final Map<String, Owner> binaryClaims = new LinkedHashMap<>();
    private final Map<Node, Slot> sites = new IdentityHashMap<>();
    private final Map<Declaration, Slot> members = new IdentityHashMap<>();
    private final Map<Erasure, Slot> erasures = new LinkedHashMap<>();
    private final Map<String, Set<String>> dependencies = new TreeMap<>();
    private final List<Dispatch> dispatches = new ArrayList<>();
    private final Set<Slot> orderingDerived = new LinkedHashSet<>();
    private final Map<Slot, String> numericDerived = new LinkedHashMap<>();
    private final Map<Declaration, Companion> companionSlots = new IdentityHashMap<>();
    private final Map<Declaration, DefaultArgument> defaultArguments = new IdentityHashMap<>();
    private final Map<Slot, List<Invocation>> derivedInvocations = new LinkedHashMap<>();
    private final Set<String> derivedOwners = new LinkedHashSet<>();
    private final List<Contribution> contributions = new ArrayList<>();
    private final List<ContributionCall> contributionCalls = new ArrayList<>();
    private final List<String> schedule;

    CheckedRuntimeAllocation(VerifiedLanguageSourceSet.Result verified, VerifiedOrderingRuntime ordering,
            List<UnitResult> numeric, Set<String> existingSources) {
        graph = verified.graph();
        var units = new LinkedHashMap<UnitResult, Writer>();
        ordering.units().forEach(unit -> units.put(unit, Writer.ORDERING));
        numeric.forEach(unit -> units.put(unit, Writer.NUMERIC));
        var occupied = new LinkedHashSet<String>();
        for (var source : existingSources)
            CheckedEmissionRuntimeProduct.claimOwner(occupied, source.substring(0, source.length() - 5).replace('/', '.'));
        for (var entry : units.entrySet()) {
            var unit = entry.getKey();
            var writer = entry.getValue();
            for (var selected : unit.selectedDeclarations()) {
                if (!selected.branch().topLevel()) continue;
                var syntax = selected.declaration();
                var site = graph.site(syntax);
                var model = site.declaration();
                var binary = canonicalBinary(model);
                var owner = reserve(occupied, writer, site, binary, javaSource(binary));
                owners.put(model, owner);
                if (syntax instanceof Tree.ObjectDefinition object) {
                    owners.put(object.getAnonymousClass(), owner);
                    reserve(occupied, writer, site, binary + "$$holder", owner.source());
                }
            }
        }
        for (var entry : units.entrySet()) for (var selected : entry.getKey().selectedDeclarations()) {
            var syntax = selected.declaration();
            var model = syntax.getDeclarationModel();
            if (model.isDefault() && model.getContainer() instanceof Declaration parent) {
                var host = owner(parent);
                var companion = host.binary() + "$impl";
                if (!binaryClaims.containsKey(key(companion)))
                    reserve(occupied, entry.getValue(), host.site(), companion, javaSource(companion));
            }
        }
        for (var entry : units.entrySet()) {
            var unit = entry.getKey();
            var path = unit.unit().sourceName();
            var edges = dependencies.computeIfAbsent(path, ignored -> new LinkedHashSet<>());
            for (var selected : unit.selectedDeclarations()) {
                var syntax = selected.declaration();
                var site = graph.site(syntax);
                for (var edge : graph.signature(site)) connect(edges, edge.target(), path);
                for (var edge : graph.expressions(site)) if (edge.kind() == CheckedDeclarationGraph.EdgeKind.READ
                        || edge.kind() == CheckedDeclarationGraph.EdgeKind.CALL) connect(edges, edge.target(), path);
                var slot = entry.getValue() == Writer.ORDERING
                        ? CheckedOrderingRuntimeProduct.allocate(syntax, this) : CheckedNumericRuntimeProduct.allocate(syntax, this);
                sites.put(syntax, slot);
                if (!(syntax instanceof Tree.TypeConstraint)) members.put(site.declaration(), slot);
                claimSlot(site, slot);
            }
        }
        for (var unit : units.keySet()) for (var refinement : unit.selectedRefinements()) {
            var site = graph.site(refinement.syntax());
            var root = members.get(refinement.inherited());
            if (root == null) throw new IllegalStateException(site.location() + ": missing checked refinement provider " + refinement.inherited());
            var slot = new Slot(binary(refinement.owner()), root.member(), root.descriptor());
            claimSlot(site, slot);
            sites.put(site.syntax(), slot);
        }
        if (binaryClaims.size() != 29 || units.size() != 17)
            throw new IllegalStateException("Unexpected selected checked allocation: " + binaryClaims.size() + " owners");
        allocateDerived(units);
        schedule = schedule();
    }

    private void allocateDerived(Map<UnitResult, Writer> units) {
        var companions = new LinkedHashSet<Declaration>();
        var trailing = new LinkedHashMap<String, Declaration>();
        for (var unit : units.keySet()) for (var selected : unit.selectedDeclarations()) {
            var syntax = selected.declaration();
            var model = syntax.getDeclarationModel();
            var site = graph.site(syntax);
            var family = units.get(unit);
            if (syntax instanceof Tree.ObjectDefinition && family == Writer.ORDERING) {
                var owner = binary(model);
                addOrdering(site, new Slot(owner, "<init>", "()V"));
                orderingDerived.add(new Slot(owner + "$$holder", "<type>", descriptor(owner + "$$holder")));
            }
            if (syntax instanceof Tree.ClassDefinition && family == Writer.ORDERING)
                trailing.put(model.getName(), model);
            if (model.isDefault() && model.getContainer() instanceof Declaration parent) {
                var owner = binary(parent);
                var allocated = slot(syntax);
                var forwarder = new Slot(owner, allocated.member(), allocated.descriptor());
                var support = companionSlots.computeIfAbsent(parent, this::companion);
                if (family == Writer.ORDERING) {
                    addOrdering(site, forwarder);
                    companions.add(parent);
                } else {
                    if (companions.add(parent)) {
                        addNumeric(site, support.accessor(), "companion-accessor");
                        addNumeric(site, support.constructor(), "companion-constructor");
                    }
                    addNumeric(site, forwarder, "default-forwarder");
                }
                forwarding(forwarder, support, allocated);
            }
            if (syntax instanceof Tree.InterfaceDefinition && (model.getName().equals("Integral") || model.getName().equals("Binary")))
                trailing.put(model.getName(), model);
        }
        var comparison = trailing.get("Comparison");
        addOrdering(graph.root(comparison), new Slot(binary(comparison), "<init>", "(Ljava/lang/String;)V"));
        for (var parent : companions) if (owners.get(parent).writer() == Writer.ORDERING) {
            var support = companionSlots.get(parent);
            addOrdering(graph.root(parent), support.accessor());
            addOrdering(graph.root(parent), support.constructor());
        }
        for (var parent : companions) {
            var support = companionSlots.get(parent);
            derivedInvocations.put(support.accessor(), List.of(new Invocation(support.constructor(), Opcode.INVOKESPECIAL)));
        }
        var integral = trailing.get("Integral");
        addNumeric(graph.root(integral), new Slot(binary(integral), "getString", "()Ljava/lang/String;"), "inherited-string-slot");
        var binary = (org.eclipse.ceylon.model.typechecker.model.Interface) trailing.get("Binary");
        var setter = (Function) binary.getDirectMember("set", null, false);
        var parameter = setter.getFirstParameterList().getParameters().getLast();
        var api = binary(binary);
        var supplier = setter.getName() + "$" + parameter.getName();
        var implementation = new Slot(api + "$impl", supplier, "(J)Z");
        var forwarder = new Slot(api, supplier, "(J)Z");
        var overload = new Slot(api, setter.getName(), "(J)Ljava/lang/Object;");
        claimSlot(graph.root(binary), implementation);
        defaultArguments.put(parameter.getModel(), new DefaultArgument(implementation, forwarder, overload));
        addNumeric(graph.root(binary), forwarder, "default-argument-forwarder");
        addNumeric(graph.root(binary), overload, "omitted-argument-overload");
        forwarding(forwarder, companionSlots.get(binary), implementation);
        derivedInvocations.put(overload, List.of(new Invocation(forwarder, Opcode.INVOKEINTERFACE),
                new Invocation(member(setter), Opcode.INVOKEINTERFACE)));
    }

    private void forwarding(Slot forwarder, Companion companion, Slot implementation) {
        derivedInvocations.put(forwarder, List.of(new Invocation(companion.accessor(), Opcode.INVOKEINTERFACE),
                new Invocation(implementation, Opcode.INVOKEVIRTUAL)));
    }

    private Companion companion(Declaration model) {
        var owner = binary(model);
        var binary = owner + "$impl";
        return new Companion(new Slot(owner, "$ceylon$language$" + model.getName() + "$impl", "()" + descriptor(binary)),
                new Slot(binary, "<init>", "(" + descriptor(owner) + ")V"));
    }

    private void addOrdering(CheckedDeclarationGraph.Site site, Slot slot) {
        claimSlot(site, slot);
        orderingDerived.add(slot);
    }

    private void addNumeric(CheckedDeclarationGraph.Site site, Slot slot, String kind) {
        claimSlot(site, slot);
        numericDerived.put(slot, kind);
    }

    Set<Slot> orderingDerived() { return Collections.unmodifiableSet(orderingDerived); }
    Map<Slot, String> numericDerived() { return Collections.unmodifiableMap(numericDerived); }
    Companion companionSlots(Declaration owner) { return companionSlots.get(owner); }
    DefaultArgument defaultArgument(Declaration parameter) { return java.util.Objects.requireNonNull(defaultArguments.get(parameter), parameter::toString); }

    private void connect(Set<String> edges, Declaration declaration, String source) {
        var owner = owners.get(declaration);
        if (owner == null && declaration != null && declaration.getContainer() instanceof Declaration container)
            owner = owners.get(container);
        if (owner != null && !owner.site().unit().sourceName().equals(source)) edges.add(owner.site().unit().sourceName());
    }

    private Owner reserve(Set<String> occupied, Writer writer, CheckedDeclarationGraph.Site site, String binary, String source) {
        try {
            CheckedEmissionRuntimeProduct.claimOwner(occupied, binary);
        } catch (IllegalStateException collision) {
            throw new IllegalStateException(site.location() + ": " + collision.getMessage(), collision);
        }
        var owner = new Owner(writer, site, binary, source);
        binaryClaims.put(key(binary), owner);
        return owner;
    }

    static String canonicalBinary(Declaration declaration) {
        var pkg = (Package) declaration.getContainer();
        return pkg.getNameAsString() + "." + SourceLibrarySymbols.ownerName(declaration.getName(),
                declaration instanceof org.eclipse.ceylon.model.typechecker.model.TypeDeclaration);
    }

    private Owner owner(Declaration model) {
        var owner = owners.get(model);
        if (owner == null) throw new IllegalStateException("Unallocated checked JVM owner: " + model.getQualifiedNameString());
        return owner;
    }

    String binary(Declaration model) { return owner(model).binary(); }
    String source(Declaration model) { return owner(model).source(); }

    String companionSource(Declaration owner) {
        var binary = binary(owner) + "$impl";
        var claim = binaryClaims.get(key(binary));
        if (claim == null) throw new IllegalStateException("Unallocated checked companion " + binary);
        return claim.source();
    }

    Slot forwarder(Function function) {
        var bound = CheckedStaticForwarders.recursiveBound(function);
        if (bound == null || !owners.containsKey(bound))
            throw new IllegalStateException(graph.root(function).location() + ": missing checked holder provider " + bound);
        var carrier = descriptor(binary(bound));
        return new Slot(binary(function), function.getName(), "(" + carrier + carrier + ")" + carrier);
    }

    Slot slot(Node site) {
        var slot = sites.get(site);
        if (slot == null) throw new IllegalStateException(graph.site(site).location() + ": unallocated checked slot");
        return slot;
    }

    Slot member(Declaration declaration) { return members.get(declaration); }
    CheckedDeclarationGraph graph() { return graph; }

    String dispatch(Node expression, Declaration declaration, Reference reference) {
        var site = dispatchSite(expression, declaration);
        var slot = members.get(declaration);
        if (slot == null || !(declaration.getContainer() instanceof Declaration container))
            throw new IllegalStateException(site.location() + ": missing checked dispatch provider " + declaration.getQualifiedNameString());
        var target = new Slot(binary(container), slot.member(), slot.descriptor());
        dispatches.add(new Dispatch(site, expression, declaration, reference, slot(site.syntax()),
                new Invocation(target, Opcode.INVOKEINTERFACE), target, null));
        return target.member();
    }

    String equality(Tree.NotEqualOp expression, Type receiver) {
        var unit = expression.getUnit();
        var object = unit.getObjectDeclaration();
        var equality = (Function) object.getDirectMember("equals", null, false);
        var comparable = receiver.getSupertype((TypeDeclaration) unit.getLanguageModuleDeclaration("Comparable"));
        var site = dispatchSite(expression, equality);
        if (comparable == null || graph.sites(equality).isEmpty() || equality.getFirstParameterList().getParameters().size() != 1
                || !equality.getFirstParameterList().getParameters().getFirst().getType().isObject()
                || !equality.getType().isExactly(unit.getBooleanType()))
            throw new IllegalStateException(site.location() + ": missing checked Object equality provider");
        var provider = new Slot(Object.class.getName(), equality.getName(),
                "(" + Object.class.descriptorString() + ")" + NumberRuntimeProduct.descriptor(equality.getType()));
        // An interface symbolic reference to a public Object method resolves to the Object slot.
        var target = new Slot(binary(comparable.getDeclaration()), provider.member(), provider.descriptor());
        dispatches.add(new Dispatch(site, expression, equality, object.getType().getTypedReference(equality, List.of()),
                slot(site.syntax()), new Invocation(target, Opcode.INVOKEINTERFACE), provider, Object.class.getModule()));
        return target.member();
    }

    Slot integerSign(Tree.QualifiedMemberExpression expression) {
        var member = (TypedDeclaration) expression.getDeclaration();
        var integer = expression.getUnit().getIntegerDeclaration();
        var site = dispatchSite(expression, member);
        if (member != integer.getDirectMember("sign", null, false) || !member.getType().isExactly(integer.getType())
                || !graph.root(integer).nativeProviders().contains("language/runtime/ceylon/language/Integer.java"))
            throw new IllegalStateException(site.location() + ": missing checked native Integer sign provider");
        var primitive = NumberRuntimeProduct.descriptor(member.getType());
        var provider = new Slot(canonicalBinary(integer), SourceLibrarySymbols.getter(member.getName()), "(" + primitive + ")" + primitive);
        dispatches.add(new Dispatch(site, expression, member, expression.getTarget(), slot(site.syntax()),
                new Invocation(provider, Opcode.INVOKESTATIC), provider, null));
        return provider;
    }

    private CheckedDeclarationGraph.Site dispatchSite(Node expression, Declaration declaration) {
        var site = graph.expressionSite(expression);
        if (site == null) throw new IllegalStateException("Unattributed checked dispatch to " + declaration);
        return site;
    }

    void verifyDispatches(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        for (var dispatch : dispatches) {
            var provider = dispatch.provider();
            if (dispatch.module() != null && !models.containsKey(provider.owner())) {
                try (var bytes = dispatch.module().getResourceAsStream(provider.owner().replace('.', '/') + ".class")) {
                    if (bytes == null) throw new IOException("Missing platform provider " + provider);
                    models.put(provider.owner(), ClassFile.of().parse(bytes.readAllBytes()));
                }
            }
            var definition = CheckedOrderingRuntimeProduct.verify(classes, models, provider);
            if (!definition.flags().has(AccessFlag.PUBLIC)
                    || definition.flags().has(AccessFlag.STATIC) != (dispatch.target().opcode() == Opcode.INVOKESTATIC))
                throw new IOException(dispatch.source().location() + ": invalid checked dispatch provider " + provider);
            if (dispatch.module() != null) {
                var target = dispatch.target().slot();
                CheckedOrderingRuntimeProduct.verify(classes, models, new Slot(target.owner(), "<type>", descriptor(target.owner())));
                var owner = models.get(target.owner());
                if (!owner.flags().has(AccessFlag.INTERFACE) || owner.methods().stream().anyMatch(method ->
                        method.methodName().equalsString(target.member()) && method.methodType().equalsString(target.descriptor())))
                    throw new IOException(dispatch.source().location() + ": interface reference does not resolve to " + provider);
            }
            requireInvoke(classes, models, dispatch.from(), dispatch.target(), dispatch.source().location());
        }
        for (var call : contributionCalls) {
            if (call.opcode() == Opcode.LREM) {
                var provider = CheckedOrderingRuntimeProduct.verify(classes, models, call.target());
                if (!provider.flags().has(AccessFlag.STATIC) || !hasOpcode(provider, call.opcode())
                        || !hasOpcode(CheckedOrderingRuntimeProduct.verify(classes, models, call.from()), call.opcode()))
                    throw new IOException(call.site().location() + ": missing checked long remainder instruction");
                continue;
            }
            if (call.target().owner().equals(Object.class.getName()) && !models.containsKey(Object.class.getName())) {
                var path = Object.class.getName().replace('.', '/') + ".class";
                try (var raw = Object.class.getModule().getResourceAsStream(path)) {
                    if (raw == null) throw new IOException("Missing platform provider " + path);
                    models.put(Object.class.getName(), ClassFile.of().parse(raw.readAllBytes()));
                }
            }
            var provider = CheckedOrderingRuntimeProduct.verify(classes, models, call.provider());
            if (provider.flags().has(AccessFlag.STATIC) != (call.opcode() == Opcode.INVOKESTATIC))
                throw new IOException(call.site().location() + ": invalid contribution invoke kind " + call.target());
            requireInvoke(classes, models, call.from(), new Invocation(call.target(), call.opcode()), call.site().location());
        }
        for (var entry : derivedInvocations.entrySet()) for (var target : entry.getValue()) {
            CheckedOrderingRuntimeProduct.verify(classes, models, target.provider());
            requireInvoke(classes, models, entry.getKey(), target, entry.getKey().symbol());
        }
    }

    private static boolean hasOpcode(java.lang.classfile.MethodModel method, Opcode opcode) {
        return method.code().orElseThrow().elementStream().anyMatch(element ->
                element instanceof java.lang.classfile.Instruction instruction && instruction.opcode() == opcode);
    }

    private static void requireInvoke(Path classes, Map<String, ClassModel> models, Slot from, Invocation invocation,
            String location) throws IOException {
        var target = invocation.slot();
        var method = CheckedOrderingRuntimeProduct.verify(classes, models, from);
        if (method.code().orElseThrow().elementStream().noneMatch(element -> element instanceof InvokeInstruction call
                && call.opcode() == invocation.opcode()
                && call.owner().asInternalName().equals(target.owner().replace('.', '/'))
                && call.name().equalsString(target.member()) && call.type().equalsString(target.descriptor())))
            throw new IOException(location + ": checked dispatch was not emitted: " + invocation);
    }

    void claimContributionOwner(Declaration declaration, Writer writer, String binary, String source) {
        var site = graph.root(declaration);
        claimOwner(site, writer, binary, source);
        owners.putIfAbsent(declaration, binaryClaims.get(key(binary)));
    }

    void claimAnchoredOwner(Node syntax, String binary, String source) {
        claimAnchoredOwner(syntax, Writer.KEYS, binary, source);
    }

    void claimAnchoredOwner(Node syntax, Writer writer, String binary, String source) {
        claimOwner(graph.site(syntax), writer, binary, source);
    }

    private void claimOwner(CheckedDeclarationGraph.Site site, Writer writer, String binary, String source) {
        var claim = new Owner(writer, site, binary, source);
        if (binaryClaims.putIfAbsent(key(binary), claim) != null || derivedOwners.contains(key(binary)))
            throw new IllegalStateException(site.location() + ": competing contribution owner " + binary);
    }

    void claimAnonymous(Declaration declaration, String binary) {
        claimAnonymous(graph.root(declaration).syntax(), binary);
    }

    void claimAnonymous(Node anchor, String binary) {
        if (binaryClaims.containsKey(key(binary)) || !derivedOwners.add(key(binary)))
            throw new IllegalStateException(graph.site(anchor).location() + ": competing derived owner " + binary);
    }

    Slot contribution(Node syntax, Slot slot, String role) {
        var site = graph.site(syntax);
        claimSlot(site, slot);
        if (!role.startsWith("omitted-") && !role.startsWith("derived-") && !role.equals("checked-constructor")) {
            sites.put(syntax, slot);
            members.put(site.declaration(), slot);
        }
        contributions.add(new Contribution(site, syntax, site.declaration(), slot, role, graph.signature(site), graph.expressions(site)));
        return slot;
    }

    DefaultArgument staticDefault(Function function, Tree.MethodDeclaration syntax, Slot supplier, Slot overload) {
        var parameter = function.getFirstParameterList().getParameters().getLast();
        var site = graph.root(function);
        var signature = graph.signature(site);
        if (syntax.getDeclarationModel() != parameter.getModel() || !parameter.isDefaulted()
                || defaultArguments.containsKey(parameter.getModel())
                || signature.stream().noneMatch(edge -> edge.kind() == CheckedDeclarationGraph.EdgeKind.PARAMETER
                        && edge.type() != null && edge.type().isExactly(parameter.getType())))
            throw new IllegalStateException(site.location() + ": invalid checked default argument");
        claimSlot(site, supplier);
        contributions.add(new Contribution(site, syntax, parameter.getModel(), supplier, "default-chooser", signature,
                graph.expressions(site)));
        contribution(site.syntax(), overload, "omitted-chooser");
        var allocation = new DefaultArgument(supplier, supplier, overload);
        defaultArguments.put(parameter.getModel(), allocation);
        return allocation;
    }

    ContributionCall contributionCall(Node anchor, Node syntax, Declaration declaration,
                                      Slot from, Slot target, Opcode opcode) {
        return contributionCall(anchor, syntax, declaration, from, target, opcode, target);
    }

    ContributionCall contributionCall(Node anchor, Node syntax, Declaration declaration,
                                      Slot from, Slot target, Opcode opcode, Slot provider) {
        var site = graph.site(anchor);
        var indexed = graph.expressionSite(syntax);
        var use = indexed == null ? site : indexed;
        var expressions = contributions.stream().filter(contribution -> contribution.site() == use)
                .findFirst().map(Contribution::expressions).orElseGet(() -> graph.expressions(use));
        var matches = expressions.stream().filter(edge -> edge.syntax() == syntax).toList();
        boolean resolved = matches.stream().anyMatch(edge -> edge.target() == declaration);
        boolean operator = matches.stream().anyMatch(edge -> edge.kind() == CheckedDeclarationGraph.EdgeKind.OPERATOR)
                && !graph.sites(declaration).isEmpty();
        var reference = matches.stream().filter(edge -> edge.target() == declaration)
                .map(CheckedDeclarationGraph.Edge::reference).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        if (!resolved && !operator)
            throw new IllegalStateException(site.location() + ": missing checked expression target " + declaration);
        var call = new ContributionCall(site, syntax, declaration, reference, from, target, opcode, provider);
        contributionCalls.add(call);
        return call;
    }

    void checkDerivedInvocation(Slot from, Slot target, Opcode opcode) {
        checkInheritedInvocation(from, target, target, opcode);
    }

    void checkInheritedInvocation(Slot from, Slot target, Slot provider, Opcode opcode) {
        var targets = new ArrayList<>(derivedInvocations.getOrDefault(from, List.of()));
        targets.add(new Invocation(target, opcode, provider));
        derivedInvocations.put(from, List.copyOf(targets));
    }

    List<Invocation> derivedInvocations(Slot slot) { return derivedInvocations.getOrDefault(slot, List.of()); }

    List<Contribution> contributions() { return List.copyOf(contributions); }
    List<ContributionCall> contributionCalls() { return List.copyOf(contributionCalls); }

    void claimSlot(CheckedDeclarationGraph.Site site, Slot slot) {
        if (slot.member().equals("<type>")) return;
        if (!binaryClaims.containsKey(key(slot.owner())) && !derivedOwners.contains(key(slot.owner())))
            throw new IllegalStateException(site.location() + ": missing checked JVM provider " + slot.owner());
        int close = slot.descriptor().indexOf(')');
        var erasure = new Erasure(slot.owner(), slot.member(), slot.descriptor().substring(0, close + 1));
        if (erasures.putIfAbsent(erasure, slot) != null)
            throw new IllegalStateException(site.location() + ": competing checked erased slot " + slot);
    }

    void publish(Writer writer, Map<String, String> generated, Map<String, String> output) {
        var expected = new LinkedHashSet<String>();
        for (var claim : binaryClaims.values()) if (claim.writer() == writer) expected.add(claim.source());
        if (!expected.equals(generated.keySet()))
            throw new IllegalStateException("Checked writer claims differ for " + writer + ": expected " + expected + ", got " + generated.keySet());
        for (var entry : generated.entrySet())
            if (output.putIfAbsent(entry.getKey(), entry.getValue()) != null)
                throw new IllegalStateException("Competing checked source writer: " + entry.getKey());
    }

    void verifyStaged(Path sourceRoot, Collection<Path> javaFiles) throws IOException {
        var staged = CheckedEmissionRuntimeProduct.stagedOwnerSources(javaFiles);
        var claimedFiles = new HashMap<Path, Owner>();
        for (var claim : binaryClaims.values()) if (claim.writer() != Writer.SHARED)
            claimedFiles.putIfAbsent(sourceRoot.resolve(claim.source()).toAbsolutePath().normalize(), claim);
        for (var entry : staged.entrySet()) {
            var actual = entry.getValue();
            var source = claimedFiles.get(actual.path());
            if (source == null) continue;
            var claim = binaryClaims.get(entry.getKey());
            if (claim == null || !source.source().equals(claim.source()) || !actual.binary().equals(claim.binary()))
                throw new IOException(source.site().location() + ": unassigned checked JVM owner " + actual.binary()
                        + " in " + source.source());
        }
        for (var claim : binaryClaims.values()) {
            var actual = staged.get(key(claim.binary()));
            if (actual == null || !actual.binary().equals(claim.binary())
                    || !sourceRoot.resolve(claim.source()).toAbsolutePath().normalize().equals(actual.path()))
                throw new IOException(claim.site().location() + ": missing checked JVM writer " + claim.binary() + " at " + claim.source());
        }
    }

    private static String key(String binary) { return SourceLibrarySymbols.ownerKey(binary, true); }
    private static String javaSource(String binary) { return binary.replace('.', '/') + ".java"; }

    int order(String source) { return schedule.indexOf(source); }

    private List<String> schedule() {
        var componentByUnit = new HashMap<String, List<String>>();
        for (var unit : dependencies.keySet()) {
            if (componentByUnit.containsKey(unit)) continue;
            var outgoing = new LinkedHashSet<String>();
            reachable(unit, outgoing);
            var component = new ArrayList<String>();
            for (var other : outgoing) {
                var incoming = new LinkedHashSet<String>();
                reachable(other, incoming);
                if (incoming.contains(unit)) component.add(other);
            }
            Collections.sort(component);
            var immutable = List.copyOf(component);
            immutable.forEach(member -> componentByUnit.put(member, immutable));
        }
        var ordered = new LinkedHashSet<List<String>>();
        var visited = new LinkedHashSet<List<String>>();
        for (var unit : dependencies.keySet()) orderComponent(componentByUnit.get(unit), componentByUnit, visited, ordered);
        return ordered.stream().flatMap(List::stream).toList();
    }

    private void reachable(String unit, Set<String> seen) {
        if (!seen.add(unit)) return;
        for (var target : dependencies.get(unit)) reachable(target, seen);
    }

    private void orderComponent(List<String> component, Map<String, List<String>> owners,
            Set<List<String>> seen, Set<List<String>> ordered) {
        if (!seen.add(component)) return;
        for (var unit : component) for (var target : dependencies.get(unit))
            orderComponent(owners.get(target), owners, seen, ordered);
        ordered.add(component);
    }
}
