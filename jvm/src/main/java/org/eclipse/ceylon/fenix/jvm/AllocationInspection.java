package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph.Edge;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph.EdgeKind;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph.Site;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** External evidence over one verified allocation. The report is never a javac or publication input. */
record AllocationInspection(String inventory, String firstMissing) {
    private static final String HEADER =
            "kind\tpath\tsha256\tsite\tposition\tdeclaration\trole\tlexical_owner\ttarget\tapplied_type\tstatus\twriter\tslot\tprovider\tevidence\n";
    private static final Comparator<Site> BY_SITE = Comparator.comparing((Site site) -> site.unit().sourceName())
            .thenComparingInt(site -> start(site.syntax())).thenComparingInt(site -> end(site.syntax()));
    private static final Comparator<Edge> BY_EDGE = Comparator.comparingInt((Edge edge) -> start(edge.syntax()))
            .thenComparingInt(edge -> end(edge.syntax())).thenComparing(edge -> edge.kind().name())
            .thenComparing(edge -> name(edge.target())).thenComparing(AllocationInspection::applied);

    static AllocationInspection inspect(VerifiedLanguageSourceSet.Result selection, NativeSourceInventory catalog,
            CheckedRuntimeAllocation allocation, Map<String, String> provenance, Path stagedRoot, Path classes) throws IOException {
        var evidence = new StringBuilder(HEADER);
        var missing = new ArrayList<String>();
        var graph = selection.graph();
        var sources = allocation.sourceReceipts();
        var receipts = new IdentityHashMap<Site, List<CheckedRuntimeAllocation.Receipt>>();
        var erasedEdges = new IdentityHashMap<Node, List<CheckedRuntimeAllocation.Receipt>>();
        var erasedDeclarations = new IdentityHashMap<Declaration, List<CheckedRuntimeAllocation.Receipt>>();
        for (var receipt : allocation.receipts()) {
            receipts.computeIfAbsent(receipt.site(), ignored -> new ArrayList<>()).add(receipt);
            if (receipt.kind() == CheckedRuntimeAllocation.Evidence.ERASED) {
                erasedEdges.computeIfAbsent(receipt.syntax(), ignored -> new ArrayList<>()).add(receipt);
                erasedDeclarations.computeIfAbsent(receipt.target(), ignored -> new ArrayList<>()).add(receipt);
            }
        }
        var callReceipts = allocation.checkedCalls();
        var calls = new IdentityHashMap<Node, List<CheckedRuntimeAllocation.CallReceipt>>();
        for (var call : callReceipts)
            calls.computeIfAbsent(call.occurrence().syntax(), ignored -> new ArrayList<>()).add(call);
        var reportedCalls = Collections.newSetFromMap(new IdentityHashMap<CheckedRuntimeAllocation.CallReceipt, Boolean>());
        var missingBodies = allocation.missingBodies();
        var sites = graph.sites().stream().sorted(BY_SITE).toList();
        var counts = new HashMap<String, Integer>();
        var siteKeys = new IdentityHashMap<Site, String>();
        for (var site : sites) {
            counts.merge(site.unit().sourceName(), 1, Integer::sum);
            siteKeys.put(site, site.unit().sourceName() + "#" + counts.get(site.unit().sourceName()));
        }
        var represented = new HashSet<String>();
        for (var unit : selection.units().stream().sorted(Comparator.comparing(unit -> unit.unit().sourceName())).toList()) {
            var path = unit.unit().sourceName();
            represented.add(path);
            evidence.append(row("unit", path, selection.sourceDigests().get(path), "", "", "", "declarations", "", "", "",
                    "CHECKED_INPUT", "", "", "", Integer.toString(counts.getOrDefault(path, 0))));
            for (var target : unit.selectedPlatformUses()) {
                var member = target.use().member();
                var key = member.key();
                evidence.append(row("platform", path, selection.sourceDigests().get(path), "", position(target.expression()),
                        name(target.expression().getDeclaration()), member.isStatic() ? "static" : "instance", "",
                        key.owner() + "." + key.name(), "", "VERIFIED_JDK_INPUT", "",
                        key.descriptor(), member.declaringOwner(), ""));
            }
        }
        for (var entry : new TreeMap<>(selection.descriptors().sourceDigests()).entrySet()) {
            represented.add(entry.getKey());
            evidence.append(row("descriptor", entry.getKey(), entry.getValue(), "", "", "", "descriptor", "", "", "",
                    "VERIFIED_INPUT", "", "", "", "pinned descriptor model"));
        }
        for (var site : sites) {
            var path = site.unit().sourceName();
            var digest = selection.sourceDigests().get(path);
            var id = siteKeys.get(site);
            var own = receipts.getOrDefault(site, List.of());
            var omission = missingBodies.stream().filter(body -> inside(site, body.site())).findFirst().orElse(null);
            var state = site.branch() != null && site.branch().disposition() == VerifiedLanguageSourceSet.Disposition.EXCLUDED
                    ? "EXCLUDED_BACKEND" : omission != null ? "UNSUPPORTED"
                    : own.stream().anyMatch(r -> primary(r.kind())) ? "RECEIPTED"
                    : erasedDeclarations.containsKey(site.declaration()) ? "ERASED" : "UNINSTRUMENTED";
            var description = omission != null ? omission.reason()
                    : state.equals("UNINSTRUMENTED") ? "no verified site-level receipt" : "";
            var line = row("site", path, digest, id, declarationPosition(site), name(site.declaration()), branch(site), "", "", "",
                    state, omission == null ? "" : "Iterable", "", omission == null ? "" : omission.owner(), description);
            evidence.append(line);
            if (omission != null && omission.site() == site) missing.add(line);
            for (var receipt : own) {
                var input = receipt.input();
                evidence.append(row("receipt", path, digest, id, position(receipt.syntax()), name(site.declaration()),
                        receipt.kind().name(), "", name(receipt.target()), "", receipt.kind().name(), receipt.writer().name(),
                        symbol(receipt.slot()), receipt.path(), receipt.proof()
                                + (input == null ? "" : " " + input.source() + " " + input.sha256())));
            }
            for (var candidate : site.nativeProviders().stream().sorted().toList()) {
                boolean selected = own.stream().anyMatch(receipt -> receipt.input() != null
                        && receipt.input().source().equals(candidate));
                evidence.append(row("native-edge", path, digest, id, declarationPosition(site), name(site.declaration()),
                        "native-counterpart", "", "", "", state.equals("EXCLUDED_BACKEND") ? state
                                : selected ? "VERIFIED_NATIVE_BINDING" : "UNINSTRUMENTED",
                        "", "", candidate, "checked native provider candidate"));
            }
            var graphEdges = new ArrayList<>(graph.signature(site));
            graphEdges.addAll(graph.expressions(site));
            graphEdges.sort(BY_EDGE);
            int ordinal = 0;
            for (var edge : graphEdges) {
                var position = position(edge.syntax().getToken() == null ? site.syntax() : edge.syntax()) + "#" + ++ordinal;
                var exactCalls = calls.getOrDefault(edge.syntax(), List.of()).stream().filter(call -> call.matches(edge)).toList();
                boolean verifiedOperator = !exactCalls.isEmpty() && edge.kind() == EdgeKind.OPERATOR;
                var erased = erasedEdges.getOrDefault(edge.syntax(), List.of()).stream()
                        .filter(receipt -> receipt.target() == edge.target()).findFirst().orElse(null);
                var target = allocation.member(edge.target());
                boolean blocked = omission != null && (edge.kind() == EdgeKind.CALL || edge.kind() == EdgeKind.READ
                        || edge.kind() == EdgeKind.DEFAULT_ARGUMENT);
                var located = row("edge", path, digest, id, position, name(site.declaration()), edge.kind().name(),
                        identity(graph.sites(edge.lexicalOwner()), siteKeys, edge.lexicalOwner()),
                        identity(graph.sites(edge.target()), siteKeys, edge.target()), applied(edge),
                        state.equals("EXCLUDED_BACKEND") ? state : blocked ? "UNSUPPORTED"
                                : erased != null ? "ERASED" : exactCalls.isEmpty() ? "UNINSTRUMENTED"
                                        : verifiedOperator ? "VERIFIED_OPERATOR" : "VERIFIED_DISPATCH",
                        erased == null ? "" : erased.writer().name(),
                        erased == null ? symbol(target) : symbol(erased.slot()),
                        erased == null ? allocation.providerSource(target) : erased.path(),
                        erased != null ? erased.proof() : blocked ? "enclosing checked body unavailable" : "");
                evidence.append(located);
                if (blocked) missing.add(located);
                for (var call : exactCalls) {
                    if (!reportedCalls.add(call))
                        throw new IllegalStateException("Duplicate verified checked occurrence at " + site.location());
                    var invoke = call.invocation();
                    evidence.append(row("dispatch", path, digest, id, position, name(site.declaration()),
                            invoke.opcode().name(), name(edge.lexicalOwner()), name(call.target()), applied(edge),
                            call.platform().isEmpty() ? "VERIFIED_DISPATCH" : "VERIFIED_JDK",
                            "", symbol(call.from()), symbol(invoke.provider()), symbol(invoke.slot()) + " " + call.platform()));
                }
            }
        }
        if (reportedCalls.size() != callReceipts.size())
            throw new IllegalStateException("Missing verified checked dispatch rows: " + (callReceipts.size() - reportedCalls.size()));
        var nativeUnits = new HashMap<String, CheckedRuntimeAllocation.SourceReceipt>();
        for (var source : sources) if (source.input() != null) nativeUnits.put(source.input().source(), source);
        for (var input : catalog.entries()) {
            represented.add(input.source());
            var unit = nativeUnits.get(input.source());
            var verified = input.sha256().equals(provenance.get(input.source()));
            var state = unit != null ? "VERIFIED_NATIVE_SOURCE"
                    : verified && input.catalogStatus().equals("JDK_MAPPED") ? "VERIFIED_JDK_MAPPING"
                    : verified ? "PIN_VERIFIED"
                    : input.catalogStatus().equals("PENDING") || input.catalogStatus().equals("EXCLUDED")
                            ? input.catalogStatus() : "UNINSTRUMENTED";
            evidence.append(row("native", input.source(), input.sha256(), "", "", "", input.catalogRole(), "", "", "",
                    state, "", "", unit == null ? "" : unit.path(), input.catalogStatus()));
        }
        for (var source : sources) {
            var input = source.input();
            evidence.append(row("allocated-source", source.path(), source.sha256(), "", "", "", "", "", "", "",
                    "VERIFIED_SOURCE", input == null ? "SHARED" : "NATIVE", "",
                    input == null ? "" : input.source(), input == null ? "" : input.catalogStatus()));
            for (var owner : source.owners().stream().sorted().toList())
                output(evidence, source, classes, owner, false);
            for (var owner : source.anonymous().stream().sorted().toList())
                output(evidence, source, classes, owner, true);
            source.providers().entrySet().stream().sorted(Comparator.comparing(entry -> symbol(entry.getKey()))).forEach(entry ->
                    evidence.append(row("source-provider", source.path(), source.sha256(), "", "", "", "", "", "", "",
                            "VERIFIED_PROVIDER", "", symbol(entry.getKey()), entry.getValue(), "")));
            source.invocations().entrySet().stream().sorted(Comparator.comparing(entry -> symbol(entry.getKey()))).forEach(entry ->
                    entry.getValue().forEach(invoke -> evidence.append(row("source-invoke", source.path(), source.sha256(), "", "", "",
                            invoke.opcode().name(), "", "", "", "VERIFIED_DISPATCH", "", symbol(entry.getKey()),
                            symbol(invoke.provider()), symbol(invoke.slot())))));
        }
        appendInputs(evidence, allocation, stagedRoot, classes, provenance, represented);
        return new AllocationInspection(evidence.toString(), HEADER + String.join("", missing.stream().limit(30).toList()));
    }

    private static boolean primary(CheckedRuntimeAllocation.Evidence kind) {
        return kind == CheckedRuntimeAllocation.Evidence.CHECKED_BODY
                || kind == CheckedRuntimeAllocation.Evidence.FORMAL_CONTRACT || kind == CheckedRuntimeAllocation.Evidence.NATIVE;
    }

    private static boolean inside(Site site, Site parent) {
        return site.unit() == parent.unit() && start(site.syntax()) >= start(parent.syntax())
                && end(site.syntax()) <= end(parent.syntax());
    }

    private static void output(StringBuilder out, CheckedRuntimeAllocation.SourceReceipt source, Path classes,
            String owner, boolean anonymous) throws IOException {
        var path = owner.replace('.', '/') + ".class";
        var bytes = Files.readAllBytes(classes.resolve(path));
        var enclosing = anonymous ? ClassFile.of().parse(bytes).findAttribute(Attributes.enclosingMethod())
                .orElseThrow().enclosingMethod().map(method -> method.name().stringValue() + method.type().stringValue()).orElse("") : "";
        out.append(row("class", path, NativeNumbers.digest(bytes), "", "", owner, anonymous ? "anonymous" : "owner", "", "", "",
                anonymous ? "DERIVED_HELPER" : "VERIFIED_OUTPUT", "", "", source.path(), enclosing));
    }

    private static void appendInputs(StringBuilder out, CheckedRuntimeAllocation allocation, Path stagedRoot, Path classes,
            Map<String, String> provenance, HashSet<String> represented) throws IOException {
        for (var entry : new TreeMap<>(provenance).entrySet()) if (!represented.contains(entry.getKey()))
            out.append(row("input", entry.getKey(), entry.getValue(), "", "", "", "", "", "", "",
                    "VERIFIED_PIN", "", "", "", ""));
        for (var path : allocation.stagedSources())
            out.append(row("staged-input", path, NativeNumbers.digest(Files.readAllBytes(stagedRoot.resolve(path))),
                    "", "", "", "java-source", "", "", "", "VERIFIED_STAGED_INPUT", "", "", "", ""));
        try (var paths = Files.walk(classes)) {
            for (var path : paths.filter(Files::isRegularFile).filter(path -> !path.toString().endsWith(".class"))
                    .sorted(Comparator.comparing(path -> relative(classes, path))).toList())
                out.append(row("resource", relative(classes, path), NativeNumbers.digest(Files.readAllBytes(path)),
                        "", "", "", "", "", "", "", "VERIFIED_OUTPUT", "", "", "", ""));
        }
    }

    private static String branch(Site site) {
        var branch = site.branch();
        return branch == null ? "shortcut" : branch.syntax() + ":" + branch.declaredBackend() + ":" + branch.effectiveBackend()
                + ":" + branch.disposition() + ":" + branch.headerLine();
    }

    private static String identity(List<Site> sites, Map<Site, String> keys, Declaration model) {
        return name(model) + (sites.isEmpty() ? "" : "@" + keys.get(sites.getFirst()));
    }

    private static String name(Declaration model) { return model == null ? "" : model.getQualifiedNameString(); }

    private static String applied(Edge edge) {
        return (edge.type() == null ? "" : edge.type().asString()) + (edge.reference() == null ? ""
                : " " + edge.reference().getTypeArgumentList().stream().map(type -> type == null ? "" : type.asString()).toList()
                    + (edge.reference().getQualifyingType() == null ? "" : " in " + edge.reference().getQualifyingType().asString()));
    }

    private static String position(Node node) {
        return position(node, node);
    }

    private static String position(Node anchor, Node interval) {
        return anchor.getToken() == null ? "" : anchor.getToken().getLine() + ":" + (anchor.getToken().getCharPositionInLine() + 1)
                + ":" + interval.getStartIndex() + "-" + interval.getEndIndex();
    }

    private static String declarationPosition(Site site) {
        var syntax = site.syntax();
        var anchor = syntax instanceof Tree.Declaration declaration && declaration.getIdentifier() != null
                ? declaration.getIdentifier() : syntax;
        return position(anchor, syntax);
    }

    private static int start(Node node) { return Objects.requireNonNullElse(node.getStartIndex(), Integer.MAX_VALUE); }
    private static int end(Node node) { return Objects.requireNonNullElse(node.getEndIndex(), Integer.MAX_VALUE); }

    private static String symbol(Slot slot) { return slot == null ? "" : slot.symbol() + slot.descriptor(); }
    private static String relative(Path root, Path path) { return root.relativize(path).toString().replace('\\', '/'); }

    private static String row(String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == null) cells[i] = "";
            else cells[i] = cells[i].replace("\t", "\\t").replace("\r", "\\r").replace("\n", "\\n");
        }
        return String.join("\t", cells) + "\n";
    }
}
