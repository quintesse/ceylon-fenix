package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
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
    enum Writer { ORDERING, NUMERIC, SUMMARY, KEYS, CONTAINERS, TYPE_PARAMETERS, ITEMS, APPLIED_INTERFACE, APPLIED_CLASS, OPEN_NOMINAL, SHARED, NATIVE }
    private record Owner(Writer writer, CheckedDeclarationGraph.Site site, String binary, String source, SourceUnit unit) {
        String location() { return site == null ? unit.input.source() : site.location(); }
    }
    static final class SourceUnit {
        private final String path;
        private final CheckedDeclarationGraph.Site site;
        private final NativeSourceInventory.Entry input;
        private final Set<String> anonymous = new LinkedHashSet<>();
        private final Map<Slot, String> providers = new LinkedHashMap<>();
        private final Set<Slot> requiredSlots = new LinkedHashSet<>();
        private byte[] bytes;

        private SourceUnit(String path, CheckedDeclarationGraph.Site site, NativeSourceInventory.Entry input) {
            this.path = path;
            this.site = site;
            this.input = input;
        }
        String path() { return path; }
        NativeSourceInventory.Entry nativeInput() { return input; }
    }
    record Contribution(CheckedDeclarationGraph.Site site, Node syntax, Declaration declaration, Slot slot, String role,
                        List<CheckedDeclarationGraph.Edge> signature, List<CheckedDeclarationGraph.Edge> expressions) {}
    record ContributionCall(CheckedDeclarationGraph.Site site, Node syntax, Declaration declaration,
                            Reference reference, Slot from, Slot target, Opcode opcode, Slot provider) {}
    enum Evidence { CHECKED_BODY, FORMAL_CONTRACT, ERASED, NATIVE, DERIVED_HELPER }
    record Receipt(CheckedDeclarationGraph.Site site, Node syntax, Declaration target, Evidence kind, Slot slot,
                   Writer writer, String path, String proof, NativeSourceInventory.Entry input) {}
    record SourceReceipt(String path, NativeSourceInventory.Entry input, String sha256,
                         List<String> owners, Set<String> anonymous, Map<Slot, String> providers,
                         Map<Slot, List<Invocation>> invocations) {}
    record CallReceipt(CheckedDeclarationGraph.Edge occurrence, Declaration target, Slot from,
                       Invocation invocation, String platform) {
        boolean matches(CheckedDeclarationGraph.Edge edge) {
            return occurrence.source() == edge.source() && occurrence.syntax() == edge.syntax()
                    && occurrence.kind() == edge.kind() && occurrence.target() == edge.target();
        }
    }
    record MissingBody(CheckedDeclarationGraph.Site site, String owner, String reason) {}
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
    private final Map<String, SourceUnit> sourceUnits = new LinkedHashMap<>();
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
    private final Map<Slot, Receipt> requiredReceipts = new LinkedHashMap<>();
    private final List<Receipt> localReceipts = new ArrayList<>();
    private final List<MissingBody> missingBodies = new ArrayList<>();
    private List<String> stagedSources = List.of();
    private boolean stagedVerified;
    private boolean outputsVerified;
    private boolean dispatchesVerified;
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
        var owner = new Owner(writer, site, binary, source, null);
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
        dispatchesVerified = false;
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
            loadPlatformProvider(models, call.provider().owner());
            var provider = CheckedOrderingRuntimeProduct.verify(classes, models, call.provider());
            if (provider.flags().has(AccessFlag.STATIC) != (call.opcode() == Opcode.INVOKESTATIC))
                throw new IOException(call.site().location() + ": invalid contribution invoke kind " + call.target());
            requireInvoke(classes, models, call.from(), new Invocation(call.target(), call.opcode()), call.site().location());
        }
        for (var entry : derivedInvocations.entrySet()) for (var target : entry.getValue()) {
            loadPlatformProvider(models, target.provider().owner());
            CheckedOrderingRuntimeProduct.verify(classes, models, target.provider());
            requireInvoke(classes, models, entry.getKey(), target, entry.getKey().symbol());
        }
        dispatchesVerified = true;
    }

    private static void loadPlatformProvider(Map<String, ClassModel> models, String owner) throws IOException {
        if (models.containsKey(owner)) return;
        var module = Object.class.getModule();
        var separator = owner.lastIndexOf('.');
        if (separator < 0 || !module.getPackages().contains(owner.substring(0, separator))) return;
        var path = owner.replace('.', '/') + ".class";
        try (var raw = module.getResourceAsStream(path)) {
            if (raw == null) throw new IOException("Missing platform provider " + path);
            models.put(owner, ClassFile.of().parse(raw.readAllBytes()));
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

    void useContributionOwner(Declaration declaration, String binary, String source) {
        var existing = binaryClaims.get(key(binary));
        if (existing == null) {
            claimContributionOwner(declaration, Writer.SHARED, binary, source);
        } else if (existing.site() != graph.root(declaration) || !existing.source().equals(source)) {
            throw new IllegalStateException(graph.root(declaration).location() + ": incompatible selected owner " + binary);
        }
    }

    void claimAnchoredOwner(Node syntax, String binary, String source) {
        claimAnchoredOwner(syntax, Writer.KEYS, binary, source);
    }

    void claimAnchoredOwner(Node syntax, Writer writer, String binary, String source) {
        claimOwner(graph.site(syntax), writer, binary, source);
    }

    private void claimOwner(CheckedDeclarationGraph.Site site, Writer writer, String binary, String source) {
        var unit = sourceUnits.get(sourceKey(source));
        if (unit != null && (!unit.path.equals(source) || unit.input != null))
            throw new IllegalStateException(site.location() + ": competing checked source writer " + source);
        var claim = new Owner(writer, site, binary, source, unit);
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

    SourceUnit reserveSource(Declaration declaration) {
        var site = graph.root(declaration);
        return reserveSource(javaSource(canonicalBinary(site.declaration())), site, null);
    }

    SourceUnit adoptSource(Declaration declaration) {
        var site = graph.root(declaration);
        var binary = canonicalBinary(site.declaration());
        var path = javaSource(binary);
        var owner = binaryClaims.get(key(binary));
        if (owner != null && (owner.site() != site || !owner.source().equals(path) || owner.unit() != null))
            throw new IllegalStateException(site.location() + ": incompatible existing projected source " + path);
        var unit = new SourceUnit(path, site, null);
        if (sourceUnits.putIfAbsent(sourceKey(path), unit) != null)
            throw new IllegalStateException(site.location() + ": competing source writer " + path);
        binaryClaims.replaceAll((key, claim) -> {
            if (!claim.source().equals(path)) return claim;
            var staged = new Owner(claim.writer(), claim.site(), claim.binary(), claim.source(), unit);
            owners.replaceAll((model, current) -> current == claim ? staged : current);
            return staged;
        });
        if (owner == null) claimContributionOwner(declaration, Writer.SHARED, binary, path);
        return unit;
    }

    void useAnchoredOwner(Node syntax, String binary, SourceUnit unit) {
        var owner = binaryClaims.get(key(binary));
        if (owner == null) claimAnchoredOwner(syntax, Writer.SHARED, binary, unit.path);
        else if (owner.unit() != unit) throw new IllegalStateException("Competing member owner " + binary);
    }

    SourceUnit reserveDerivedSource(Declaration declaration, String binary) {
        var site = graph.root(declaration);
        var unit = reserveSource(javaSource(binary), site, null);
        claimOwner(site, Writer.SHARED, binary, unit.path());
        return unit;
    }

    SourceUnit reserveWhole(NativeSourceInventory.Entry input) throws IOException {
        if (!input.wholeOwner()) throw new IOException("Not an admitted whole native source: " + input.source());
        return reserveNative(input);
    }

    SourceUnit reserveAdapted(NativeSourceInventory.Entry input) throws IOException {
        if (!input.adaptedWhole()) throw new IOException("Not an admitted adapted native source: " + input.source());
        return reserveNative(input);
    }

    private SourceUnit reserveNative(NativeSourceInventory.Entry input) throws IOException {
        var binary = input.classPath().substring(0, input.classPath().length() - ".class".length()).replace('/', '.');
        if (binaryClaims.containsKey(key(binary)) || derivedOwners.contains(key(binary)))
            throw new IOException("Competing native JVM owner " + binary);
        var unit = reserveSource(input.javaPath(), null, input);
        binaryClaims.put(key(binary), new Owner(Writer.NATIVE, null, binary, unit.path, unit));
        return unit;
    }

    private SourceUnit reserveSource(String path, CheckedDeclarationGraph.Site site, NativeSourceInventory.Entry input) {
        if (binaryClaims.values().stream().anyMatch(owner -> sourceKey(owner.source()).equals(sourceKey(path))))
            throw new IllegalStateException("Competing source writer: " + path);
        var unit = new SourceUnit(path, site, input);
        if (sourceUnits.putIfAbsent(sourceKey(path), unit) != null)
            throw new IllegalStateException("Competing source writer: " + path);
        return unit;
    }

    void define(SourceUnit unit, String java) throws IOException {
        requireUnit(unit);
        if (unit.site == null || java == null) throw new IOException("Missing finalized checked source: " + unit.path);
        var binary = unit.path.substring(0, unit.path.length() - ".java".length()).replace('/', '.');
        var owner = binaryClaims.get(key(binary));
        if (owner == null || owner.unit() != unit)
            throw new IOException("Missing checked source owner: " + binary + " at " + unit.path);
        defineBytes(unit, java.getBytes(StandardCharsets.UTF_8));
    }

    void whole(SourceUnit unit, byte[] bytes) throws IOException {
        checkNativeSource(unit, bytes);
        if (!unit.input.wholeOwner()) throw new IllegalArgumentException("Expected a whole native owner: " + unit.path);
        defineBytes(unit, bytes.clone());
    }

    byte[] adapt(SourceUnit unit, byte[] bytes, java.util.function.UnaryOperator<String> transform) throws IOException {
        checkNativeSource(unit, bytes);
        if (!unit.input.adaptedWhole()) throw new IllegalArgumentException("Expected an adapted native owner: " + unit.path);
        var projected = transform.apply(new String(bytes, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
        defineBytes(unit, projected);
        return projected.clone();
    }

    private void checkNativeSource(SourceUnit unit, byte[] bytes) throws IOException {
        requireUnit(unit);
        if (unit.input == null) throw new IllegalArgumentException("Expected native source: " + unit.path);
        if (bytes == null || !NativeNumbers.digest(bytes).equals(unit.input.sha256()))
            throw new IOException("Pinned language source mismatch: " + unit.input.source());
    }

    private static void defineBytes(SourceUnit unit, byte[] bytes) throws IOException {
        if (unit.bytes != null) throw new IOException("Competing source writer: " + unit.path);
        unit.bytes = bytes;
    }

    void requireSource(SourceUnit consumer, Slot provider, String providerPath) {
        requireUnit(consumer);
        var prior = consumer.providers.putIfAbsent(provider, providerPath);
        if (prior != null && !prior.equals(providerPath))
            throw new IllegalStateException(consumer.path + ": competing staged provider paths for " + provider);
    }

    void requireSourceCall(SourceUnit consumer, Slot from, Slot provider, String providerPath, Opcode opcode) {
        var caller = binaryClaims.get(key(from.owner()));
        if ((caller == null || caller.unit() != consumer) && !consumer.anonymous.contains(from.owner()))
            throw new IllegalArgumentException("Call site is outside its source: " + from);
        requireSource(consumer, provider, providerPath);
        checkDerivedInvocation(from, provider, opcode);
    }

    void requireSlot(SourceUnit unit, Slot slot) {
        requireUnit(unit);
        var owner = binaryClaims.get(key(slot.owner()));
        if (owner == null || owner.unit() != unit)
            throw new IllegalArgumentException("Required slot is outside its source: " + slot);
        unit.requiredSlots.add(slot);
    }

    void requireBody(SourceUnit unit, Node syntax, Slot slot) {
        requireBody(unit, syntax, slot, "checked lowering and executable slot");
    }

    void requireBody(SourceUnit unit, Node syntax, Slot slot, String proof) {
        if (!slot.equals(sites.get(syntax))) throw new IllegalArgumentException("Unlowered checked body: " + slot);
        requireSlot(unit, slot);
        receipt(syntax, slot, Evidence.CHECKED_BODY, proof, null);
    }

    void requireFormal(SourceUnit unit, Node syntax, Slot slot, String signature) {
        var site = graph.site(syntax);
        if (!site.declaration().isFormal()) throw new IllegalArgumentException(site.location() + ": expected a checked formal");
        claimSlot(site, slot);
        requireSlot(unit, slot);
        sites.put(syntax, slot);
        members.put(site.declaration(), slot);
        receipt(syntax, slot, Evidence.FORMAL_CONTRACT, signature, null);
    }

    void requireDerived(Node syntax, Slot slot) {
        receipt(syntax, slot, Evidence.DERIVED_HELPER, "checked origin and executable derived slot", null);
    }

    void requireAnonymousBody(SourceUnit unit, Node syntax, Slot slot) {
        requireUnit(unit);
        var site = graph.site(syntax);
        if (!unit.anonymous.contains(slot.owner()) || !slot.equals(erasures.get(erasure(slot)))
                || requiredReceipts.putIfAbsent(slot, new Receipt(site, syntax, site.declaration(),
                        Evidence.DERIVED_HELPER, slot, Writer.SHARED, unit.path,
                        "checked origin and executable anonymous slot", null)) != null)
            throw new IllegalStateException(site.location() + ": invalid checked anonymous slot " + slot);
    }

    void requireNativeSpan(Node syntax, Slot slot, NativeSourceInventory.Entry input, byte[] raw, int first, int last)
            throws IOException {
        var site = graph.site(syntax);
        if (!site.nativeProviders().contains(input.source()) || !input.sha256().equals(NativeNumbers.digest(raw))
                || first <= 0 || last < first)
            throw new IOException(site.location() + ": invalid pinned native source span " + input.source());
        receipt(syntax, slot, Evidence.NATIVE, first + "-" + last, input);
    }

    void requireNativeForwarder(Node syntax, Declaration receiver, Slot slot, NativeSourceInventory.Entry input,
            byte[] raw, int first, int last) throws IOException {
        var owner = graph.root(receiver);
        if (!owner.nativeProviders().contains(input.source()) || !input.sha256().equals(NativeNumbers.digest(raw))
                || first <= 0 || last < first)
            throw new IOException(owner.location() + ": invalid pinned native forwarder " + input.source());
        receipt(syntax, slot, Evidence.NATIVE, first + "-" + last, input);
    }

    private void receipt(Node syntax, Slot slot, Evidence kind, String proof, NativeSourceInventory.Entry input) {
        var site = graph.site(syntax);
        var owner = binaryClaims.get(key(slot.owner()));
        if (owner == null || !slot.equals(erasures.get(erasure(slot)))
                || requiredReceipts.putIfAbsent(slot, new Receipt(site, syntax, site.declaration(),
                        kind, slot, owner.writer(), owner.source(), proof, input)) != null)
            throw new IllegalStateException(site.location() + ": competing or unallocated receipt " + slot);
    }

    void unsupportedBody(Node syntax, String owner, String reason) {
        var site = graph.site(syntax);
        if (!site.executable() || !binaryClaims.containsKey(key(owner)))
            throw new IllegalArgumentException(site.location() + ": unsupported body requires its selected checked owner");
        missingBodies.add(new MissingBody(site, owner, reason));
    }

    void eraseLocal(Node body, Slot provider, CheckedStreamBody.Site lowered) {
        var site = graph.site(body);
        var receipt = requiredReceipts.get(provider);
        if ((!provider.equals(sites.get(body)) && (receipt == null || receipt.site() != site)) || lowered.target() == null) return;
        if (lowered.kind().equals("read")) {
            var use = graph.expressionSite(lowered.syntax());
            if (use == null || graph.expressions(use).stream().noneMatch(edge -> edge.syntax() == lowered.syntax()
                    && edge.kind() == CheckedDeclarationGraph.EdgeKind.LOCAL && edge.target() == lowered.target()))
                throw new IllegalStateException(site.location() + ": missing checked bound local read");
        }
        var owner = binaryClaims.get(key(provider.owner()));
        localReceipts.add(new Receipt(site, lowered.syntax(), lowered.target(), Evidence.ERASED, provider, owner.writer(),
                owner.source(), lowered.kind() + " represented in enclosing lowered body", null));
    }

    void eraseInvocationReads(ContributionCall call) {
        if (!(call.syntax() instanceof Tree.InvocationExpression invocation)
                || !(invocation.getPrimary() instanceof Tree.StaticMemberOrTypeExpression primary)
                || primary.getDeclaration() != call.declaration() || !contributionCalls.contains(call))
            throw new IllegalArgumentException("A checked invocation receipt is required to account for its source references");
        eraseReads(call.site(), primary, call.from(), "resolved callee reference represented by verified invocation");
        if (primary instanceof Tree.QualifiedMemberOrTypeExpression qualified
                && qualified.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
            eraseReads(call.site(), qualifier, call.from(), "qualifying type represented by verified constructor invocation");
    }

    void eraseRefinementRead(Node origin, Node syntax, Slot provider) {
        var site = graph.site(origin);
        var receipt = requiredReceipts.get(provider);
        if (!(syntax instanceof Tree.SpecifierStatement refinement) || receipt == null || receipt.site() != site
                || receipt.kind() != Evidence.CHECKED_BODY || refinement.getDeclaration() != site.declaration())
            throw new IllegalArgumentException(site.location() + ": a checked refinement body is required to account for its binding");
        var target = refinement.getBaseMemberExpression();
        if (target instanceof Tree.ParameterizedExpression parameterized) target = parameterized.getPrimary();
        eraseReads(site, target, provider, "refinement binding represented by its verified executable slot");
    }

    private void eraseReads(CheckedDeclarationGraph.Site anchor, Node syntax, Slot provider, String proof) {
        var use = graph.expressionSite(syntax);
        if (use == null) return;
        var owner = binaryClaims.get(key(provider.owner()));
        for (var occurrence : graph.expressions(use)) if (occurrence.syntax() == syntax
                && occurrence.kind() == CheckedDeclarationGraph.EdgeKind.READ && occurrence.target() != null)
            localReceipts.add(new Receipt(anchor, syntax, occurrence.target(), Evidence.ERASED, provider,
                    owner.writer(), owner.source(), proof, null));
    }

    void sourceAnonymous(SourceUnit unit, String binary) {
        requireUnit(unit);
        if (!derivedOwners.contains(key(binary)) && unit.input == null)
            throw new IllegalArgumentException("Expected checked anonymous owner: " + binary);
        if (unit.input != null && (binaryClaims.containsKey(key(binary)) || !derivedOwners.add(key(binary))))
            throw new IllegalStateException("Competing native derived owner: " + binary);
        unit.anonymous.add(binary);
    }

    void sourceNativeMember(SourceUnit unit, String binary) {
        requireUnit(unit);
        var outer = unit.input.classPath().substring(0, unit.input.classPath().length() - ".class".length()).replace('/', '.');
        if (!binary.startsWith(outer + "$") || derivedOwners.contains(key(binary))
                || binaryClaims.putIfAbsent(key(binary), new Owner(Writer.NATIVE, null, binary, unit.path, unit)) != null)
            throw new IllegalStateException("Competing native member owner: " + binary);
    }

    private void requireUnit(SourceUnit unit) {
        if (sourceUnits.get(sourceKey(unit.path)) != unit)
            throw new IllegalArgumentException("Source belongs to another allocation: " + unit.path);
    }

    List<Path> stageInto(Path root, Collection<Path> otherSources, Map<String, String> provenance) throws IOException {
        var occupied = new java.util.HashSet<String>();
        var absoluteRoot = root.toAbsolutePath().normalize();
        for (var path : otherSources) {
            var source = absoluteRoot.relativize(path.toAbsolutePath().normalize()).toString().replace('\\', '/');
            if (!occupied.add(sourceKey(source))) throw new IOException("Competing staged source path: " + source);
        }
        for (var unit : sourceUnits.values()) {
            if (!occupied.add(sourceKey(unit.path)) || Files.exists(root.resolve(unit.path)))
                throw new IOException("Competing staged source path: " + unit.path);
            if (unit.bytes == null) throw new IOException("Missing allocated source bytes: " + unit.path);
            for (var slot : unit.requiredSlots)
                if (!slot.equals(erasures.get(erasure(slot))))
                    throw new IOException("Missing allocated checked erased slot: " + slot);
        }
        var paths = new ArrayList<Path>();
        for (var unit : sourceUnits.values()) {
            var path = root.resolve(unit.path);
            Files.createDirectories(path.getParent());
            paths.add(Files.write(path, unit.bytes, StandardOpenOption.CREATE_NEW));
            if (unit.input != null) provenance.put(unit.input.source(), unit.input.sha256());
        }
        return List.copyOf(paths);
    }

    void verifySourceOutputs(Path classes) throws IOException {
        outputsVerified = false;
        var models = new HashMap<String, ClassModel>();
        for (var owner : binaryClaims.values()) if (owner.unit() != null)
            verifySourceClass(classes, owner.unit(), owner.binary(), false);
        for (var unit : sourceUnits.values()) {
            for (var binary : unit.anonymous) verifySourceClass(classes, unit, binary, true);
            for (var provider : unit.providers.keySet()) CheckedOrderingRuntimeProduct.verify(classes, models, provider);
        }
        for (var receipt : requiredReceipts.values()) {
            var method = CheckedOrderingRuntimeProduct.verify(classes, models, receipt.slot());
            boolean formal = receipt.kind() == Evidence.FORMAL_CONTRACT;
            if (formal ? method.code().isPresent() || !method.flags().has(AccessFlag.ABSTRACT)
                        || !method.flags().has(AccessFlag.PUBLIC) || !method.findAttribute(Attributes.signature())
                                .map(signature -> signature.signature().stringValue())
                                .orElse(receipt.slot().descriptor()).equals(receipt.proof())
                    : method.code().isEmpty())
                throw new IOException(receipt.site().location() + ": invalid verified receipt " + receipt.slot());
        }
        for (var missing : missingBodies) {
            var model = models.get(missing.owner());
            if (model == null || model.methods().stream().anyMatch(method ->
                    method.methodName().equalsString(missing.site().declaration().getName())))
                throw new IOException(missing.site().location() + ": stale unsupported-body receipt");
        }
        outputsVerified = true;
    }

    private static void verifySourceClass(Path classes, SourceUnit unit, String binary, boolean anonymous) throws IOException {
        var internal = binary.replace('.', '/');
        var model = ClassFile.of().parse(classes.resolve(internal + ".class"));
        var file = unit.path.substring(unit.path.lastIndexOf('/') + 1);
        if (!model.thisClass().asInternalName().equals(internal)
                || model.findAttribute(Attributes.sourceFile()).stream().noneMatch(attribute -> attribute.sourceFile().equalsString(file))
                || anonymous && (model.findAttribute(Attributes.enclosingMethod()).isEmpty()
                    || model.findAttribute(Attributes.innerClasses()).stream().flatMap(attribute -> attribute.classes().stream())
                            .noneMatch(entry -> entry.innerClass().asInternalName().equals(internal) && entry.innerName().isEmpty())))
            throw new IOException("Invalid allocated source output " + binary + " from " + unit.path);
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
        if (erasures.putIfAbsent(erasure(slot), slot) != null)
            throw new IllegalStateException(site.location() + ": competing checked erased slot " + slot);
    }

    private static Erasure erasure(Slot slot) {
        return new Erasure(slot.owner(), slot.member(), slot.descriptor().substring(0, slot.descriptor().indexOf(')') + 1));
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
        stagedVerified = false;
        outputsVerified = false;
        dispatchesVerified = false;
        var staged = CheckedEmissionRuntimeProduct.stagedOwnerSources(javaFiles);
        var claimedFiles = new HashMap<Path, Owner>();
        for (var claim : binaryClaims.values()) if (claim.writer() != Writer.SHARED || claim.unit() != null)
            claimedFiles.putIfAbsent(sourceRoot.resolve(claim.source()).toAbsolutePath().normalize(), claim);
        for (var entry : staged.entrySet()) {
            var actual = entry.getValue();
            var source = claimedFiles.get(actual.path());
            if (source == null) continue;
            var claim = binaryClaims.get(entry.getKey());
            if (claim == null || !source.source().equals(claim.source()) || !actual.binary().equals(claim.binary()))
                throw new IOException(source.location() + ": unassigned checked JVM owner " + actual.binary()
                        + " in " + source.source());
        }
        for (var claim : binaryClaims.values()) {
            var actual = staged.get(key(claim.binary()));
            if (actual == null || !actual.binary().equals(claim.binary())
                    || !matchesSourcePath(sourceRoot, claim.source(), actual.path()))
                throw new IOException(claim.location() + ": missing checked JVM writer " + claim.binary() + " at " + claim.source());
        }
        for (var unit : sourceUnits.values()) {
            if (!Arrays.equals(unit.bytes, Files.readAllBytes(sourceRoot.resolve(unit.path))))
                throw new IOException("Staged source differs from its checked allocation: " + unit.path);
            for (var provider : unit.providers.keySet()) verifySourceProvider(unit, provider, sourceRoot, staged);
        }
        stagedSources = javaFiles.stream().map(path -> sourceRoot.toAbsolutePath().normalize()
                .relativize(path.toAbsolutePath().normalize()).toString().replace('\\', '/')).sorted().toList();
        stagedVerified = true;
    }

    List<Receipt> receipts() {
        requireVerified();
        var receipts = new ArrayList<>(requiredReceipts.values());
        receipts.addAll(localReceipts);
        return List.copyOf(receipts);
    }

    List<SourceReceipt> sourceReceipts() {
        requireVerified();
        var receipts = new ArrayList<SourceReceipt>();
        for (var unit : sourceUnits.values()) {
            var owners = binaryClaims.values().stream().filter(owner -> owner.unit() == unit).map(Owner::binary).toList();
            var calls = new LinkedHashMap<Slot, List<Invocation>>();
            for (var entry : derivedInvocations.entrySet())
                if (owners.contains(entry.getKey().owner()) || unit.anonymous.contains(entry.getKey().owner()))
                    calls.put(entry.getKey(), entry.getValue());
            receipts.add(new SourceReceipt(unit.path, unit.input, NativeNumbers.digest(unit.bytes), owners, Set.copyOf(unit.anonymous),
                    Map.copyOf(unit.providers), Map.copyOf(calls)));
        }
        return List.copyOf(receipts);
    }

    List<CallReceipt> checkedCalls() {
        requireVerified();
        var calls = new ArrayList<CallReceipt>();
        for (var dispatch : dispatches)
            calls.add(new CallReceipt(checkedOccurrence(dispatch.syntax(), dispatch.declaration()),
                    dispatch.declaration(), dispatch.from(), new Invocation(dispatch.target().slot(),
                            dispatch.target().opcode(), dispatch.provider()),
                    dispatch.module() == null ? "" : dispatch.module().getName()));
        for (var call : contributionCalls)
            calls.add(new CallReceipt(checkedOccurrence(call.syntax(), call.declaration()),
                    call.declaration(), call.from(), new Invocation(call.target(), call.opcode(), call.provider()),
                    call.provider().owner().equals("java.lang.Object") ? "java.base" : ""));
        return List.copyOf(calls);
    }

    private CheckedDeclarationGraph.Edge checkedOccurrence(Node syntax, Declaration resolved) {
        var source = dispatchSite(syntax, resolved);
        var candidates = graph.expressions(source).stream().filter(edge -> edge.syntax() == syntax
                && edge.kind() != CheckedDeclarationGraph.EdgeKind.DEFAULT_ARGUMENT).toList();
        var exact = candidates.stream().filter(edge -> edge.target() == resolved).toList();
        if (exact.isEmpty())
            exact = candidates.stream().filter(edge -> edge.target() != null && edge.target().getRefinedDeclaration() == resolved
                    || edge.kind() == CheckedDeclarationGraph.EdgeKind.OPERATOR && edge.target() == null).toList();
        if (exact.size() != 1)
            throw new IllegalStateException(source.location() + ": ambiguous or missing verified occurrence of " + resolved);
        return exact.getFirst();
    }

    List<MissingBody> missingBodies() { requireVerified(); return List.copyOf(missingBodies); }
    List<String> stagedSources() { requireVerified(); return stagedSources; }

    String providerSource(Slot slot) {
        var owner = slot == null ? null : binaryClaims.get(key(slot.owner()));
        return owner == null ? "" : owner.source();
    }

    private void requireVerified() {
        if (!stagedVerified || !outputsVerified || !dispatchesVerified)
            throw new IllegalStateException("Allocation receipts require verified sources, outputs and dispatches");
    }

    void verifySourceProvider(SourceUnit unit, Slot provider, Path sourceRoot,
            Map<String, CheckedEmissionRuntimeProduct.StagedOwner> staged) throws IOException {
        requireUnit(unit);
        var path = unit.providers.get(provider);
        if (path == null) throw new IllegalArgumentException(unit.path + ": unallocated source provider " + provider);
        var binary = provider.owner();
        var actual = staged.get(key(binary));
        if (actual == null || !actual.binary().equals(binary) || !matchesSourcePath(sourceRoot, path, actual.path()))
            throw new IOException(unit.path + ": missing staged JVM provider " + binary + " at " + path);
    }

    private static String key(String binary) { return SourceLibrarySymbols.ownerKey(binary, true); }
    private static String sourceKey(String path) { return path.toLowerCase(Locale.ROOT); }
    private static boolean matchesSourcePath(Path root, String path, Path actual) {
        return root.resolve(path).toAbsolutePath().normalize().toString().equals(actual.toString());
    }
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
