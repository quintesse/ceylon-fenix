package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassModel;
import java.nio.file.Path;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Disposition;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.*;

/** Allocates and reconciles the original selected numeric protocol declarations and callable holders. */
final class CheckedNumericRuntimeProduct {
    static final String BINDINGS = "checked-numeric.tsv";
    private static final String PREFIX = "ceylon.language.";
    private static final String OBJECT = "Ljava/lang/Object;";

    private record Site(String source, Node syntax, Declaration declaration, String kind, Slot slot) {}

    record Emission(Map<Branch, LanguageSelectionReport.Binding> branches, List<Site> sites,
                    Map<Slot, String> derived, Map<String, String> sourceDigests, CheckedDeclarationGraph graph) {
        String bindings(Path classes) throws IOException {
            var files = new HashMap<String, ClassModel>();
            var out = new StringBuilder("kind\tsource\tline\tdeclaration\towner\tmember\tdescriptor\n");
            for (var site : sites) {
                var slot = site.slot();
                var line = site.syntax().getToken().getLine();
                row(out, site.kind(), site.source(), line, site.declaration().getQualifiedNameString(), slot);
                if (site.kind().equals("refines")) continue;
                var method = verify(classes, files, slot);
                if (site.kind().equals("body") || site.kind().equals("default-argument")) {
                    for (var target : graph.attributedReferences(site.source(), site.syntax()))
                        row(out, "checked-reference", site.source(), line, target, slot);
                }
                if (method != null) {
                    method.findAttribute(Attributes.signature()).ifPresent(signature -> row(out, "jvm-signature",
                            site.source(), line, signature.signature().stringValue(), slot));
                    if (method.code().isPresent()) calls(out, "jvm-call", site.source(), line, slot, method);
                }
                if (site.syntax() instanceof Tree.InterfaceDefinition face) {
                    var model = face.getDeclarationModel();
                    for (var parent : model.getSatisfiedTypes())
                        row(out, "satisfaction", site.source(), line, parent.asString(), slot);
                    for (var actual : model.getCaseTypes())
                        row(out, "self-case", site.source(), line, actual.asString(), slot);
                    files.get(slot.owner()).findAttribute(Attributes.signature()).ifPresent(signature -> row(out,
                            "jvm-signature", site.source(), line, signature.signature().stringValue(), slot));
                }
                if (site.syntax() instanceof Tree.TypeConstraint constraint)
                    for (var constraintType : constraint.getDeclarationModel().getSatisfiedTypes())
                        row(out, "constraint", site.source(), line, constraintType.asString(), slot);
            }
            for (var entry : derived.entrySet()) {
                var slot = entry.getKey();
                row(out, entry.getValue(), "", 0, "", slot);
                var method = verify(classes, files, slot);
                if (method != null && method.code().isPresent()) calls(out, "derived-call", "", 0, slot, method);
            }
            var source = "language/runtime/ceylon/language/Byte.java";
            for (var slot : List.of(new Slot(PREFIX + "Byte", "set", "(JZ)" + OBJECT), new Slot(PREFIX + "Byte", "set", "(J)" + OBJECT),
                    new Slot(PREFIX + "Byte", "plus", "(" + OBJECT + ")" + OBJECT),
                    new Slot(PREFIX + "Byte", "minus", "(" + OBJECT + ")" + OBJECT),
                    new Slot(PREFIX + "Byte", "getNegated", "()" + OBJECT))) {
                row(out, "native-bridge", source, 0, "Byte", slot);
                calls(out, "native-call", source, 0, slot, verify(classes, files, slot));
            }
            return out.toString();
        }
    }

    static List<UnitResult> units(VerifiedLanguageSourceSet.Result source) {
        var paths = new HashSet<String>();
        for (var resource : VerifiedNumericUnit.EXPORT_PROTOCOLS)
            paths.add("language/src/ceylon/language/" + resource.name() + ".ceylon");
        for (var descriptor : VerifiedLanguageFunction.DESCRIPTORS)
            if (VerifiedLanguageFunction.arithmeticName(descriptor.name()))
                paths.add("language/src/ceylon/language/" + descriptor.resource().file() + ".ceylon");
        return source.units().stream().filter(unit -> paths.contains(unit.unit().sourceName())).toList();
    }

    static Emission emit(VerifiedLanguageSourceSet.Result source, VerifiedOrderingRuntime ordering, CheckedRuntimeAllocation allocation,
            Map<String, String> output, List<Diagnostic> diagnostics) {
        var faces = VerifiedNumericUnit.EXPORT_PROTOCOLS.stream().map(resource -> VerifiedNumericUnit.verifiedExport(resource, source)).toList();
        var functions = VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d -> VerifiedLanguageFunction.arithmeticName(d.name()))
                .map(d -> VerifiedLanguageFunction.verifiedExport(d, source)).toList();
        var units = Collections.newSetFromMap(new IdentityHashMap<CheckedUnit, Boolean>());
        for (var face : faces) units.add(face.unit());
        for (var function : functions) units.add(function.unit());
        var sites = new ArrayList<Site>();
        var branches = new IdentityHashMap<Branch, LanguageSelectionReport.Binding>();
        var sourceDigests = new TreeMap<String, String>();
        for (var unit : source.units()) if (units.contains(unit.unit())) {
            var path = unit.unit().sourceName();
            sourceDigests.put(path, Objects.requireNonNull(source.sourceDigests().get(path)));
            for (var retained : unit.selectedDeclarations()) {
                var syntax = retained.declaration();
                var declaration = syntax.getDeclarationModel();
                var slot = allocation.slot(syntax);
                var kind = switch (syntax) {
                    case Tree.InterfaceDefinition ignored -> "owner";
                    case Tree.TypeParameterDeclaration ignored -> "parameter";
                    case Tree.TypeConstraint ignored -> "bound";
                    default -> declaration.isFormal() ? "formal" : "body";
                };
                sites.add(new Site(path, syntax, declaration, kind, slot));
                branches.put(retained.branch(), new LanguageSelectionReport.Binding(slot.owner(), slot.member(), slot.descriptor(),
                        "Checked numeric " + kind));
                if (declaration.isDefault() && declaration.isActual()) rowRefinement(sites, path, syntax, declaration, slot);
            }
            if (unit.declarations().stream().filter(branch -> branch.disposition() == Disposition.CEYLON)
                    .anyMatch(branch -> !branches.containsKey(branch)) || !unit.selectedRefinements().isEmpty())
                throw new IllegalStateException("Unaccounted checked numeric site in " + path);
        }
        var lowering = new ScalarLowering(diagnostics);
        lowering.checkedAllocation(allocation);
        var protocols = new ArrayList<>(faces);
        VerifiedNumericUnit.RESOURCES.stream().filter(resource -> List.of("Ordinal", "Enumerable").contains(resource.name()))
                .map(resource -> VerifiedNumericUnit.verifiedExport(resource, source)).forEach(protocols::add);
        lowering.registerCheckedNumeric(protocols, ordering.comparable(), ordering.comparison(), true);
        var generated = new TreeMap<String, String>();
        for (var face : faces.stream().sorted(Comparator.comparingInt(face -> allocation.order(face.unit().sourceName()))).toList()) {
            var owner = face.declaration();
            var lowered = lowering.lowerNumericInterface(face);
            if (lowered == null || !diagnostics.isEmpty()) throw new IllegalStateException("Cannot lower checked " + owner.getName() + ": " + diagnostics);
            ScalarIr.Expr defaultBit = null;
            if (owner.getName().equals("Binary")) {
                var target = owner.getDirectMember("set", null, false);
                var setter = (Tree.MethodDeclaration) face.metadataOwners().stream()
                        .filter(node -> node.getDeclarationModel() == target).findFirst().orElseThrow();
                var syntax = (Tree.ValueParameterDeclaration) setter.getParameterLists().getFirst().getParameters().getLast();
                defaultBit = lowering.lowerNumericDefault(syntax);
                sites.add(new Site(face.unit().sourceName(), syntax, syntax.getParameterModel().getModel(), "default-argument",
                        allocation.defaultArgument(syntax.getParameterModel().getModel()).supplier()));
            }
            generated.putAll(JavaEmitter.emitCheckedNumericInterface(lowered, owner, defaultBit, allocation));
        }
        for (var function : functions) {
            var lowered = lowering.lowerExtremum(function);
            if (lowered == null || !diagnostics.isEmpty()) throw new IllegalStateException("Cannot lower checked " + function.declaration().getName() + ": " + diagnostics);
            var slot = allocation.member(function.declaration());
            var variable = function.declaration().getTypeParameters().getFirst().getName();
            generated.put(slot.source(), JavaEmitter.emitCheckedNumericHolder(slot.member(),
                    allocation.binary(CheckedStaticForwarders.recursiveBound(function.declaration())),
                    variable, lowered));
        }
        allocation.publish(CheckedRuntimeAllocation.Writer.NUMERIC, generated, output);
        return new Emission(Collections.unmodifiableMap(branches), List.copyOf(sites), allocation.numericDerived(),
                Map.copyOf(sourceDigests), allocation.graph());
    }

    private static void rowRefinement(List<Site> sites, String path, Node syntax, Declaration declaration, Slot slot) {
        sites.add(new Site(path, syntax, declaration.getRefinedDeclaration(), "refines", slot));
    }

    static Slot allocate(Tree.Declaration syntax, CheckedRuntimeAllocation allocation) {
        var model = syntax.getDeclarationModel();
        if (model.isToplevel() && model instanceof Function function)
            return allocation.forwarder(function);
        if (model instanceof TypeDeclaration) {
            var owner = allocation.binary(syntax instanceof Tree.InterfaceDefinition ? model : (Declaration) model.getContainer());
            return new Slot(owner, "<type>", descriptor(owner));
        }
        var member = (TypedDeclaration) model;
        var owner = allocation.binary((Declaration) model.getContainer()) + (model.isDefault() ? "$impl" : "");
        var inputs = member instanceof Function function ? function.getFirstParameterList().getParameters().stream()
                .map(parameter -> NumberRuntimeProduct.descriptor(parameter.getType())).toList() : List.<String>of();
        return new Slot(owner, LinkedNumericProtocols.javaName(member),
                "(" + String.join("", inputs) + ")" + NumberRuntimeProduct.descriptor(member.getType()));
    }

}
