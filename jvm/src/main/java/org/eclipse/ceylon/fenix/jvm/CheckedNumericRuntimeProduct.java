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
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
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
                    Map<Slot, String> derived, Map<String, String> sourceDigests) {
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
                    var checkedReferences = new TreeSet<String>();
                    site.syntax().visit(new Visitor() {
                        @Override public void visit(Tree.MemberOrTypeExpression expression) {
                            var target = expression.getDeclaration();
                            if (target != null && !target.isParameter())
                                checkedReferences.add(target.getRefinedDeclaration().getQualifiedNameString());
                            super.visit(expression);
                        }
                    }.setExceptionHandler((error, node) -> { throw new IllegalStateException("Numeric dependency traversal", error); }));
                    for (var target : checkedReferences) row(out, "checked-reference", site.source(), line, target, slot);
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

    static Emission emit(VerifiedLanguageSourceSet.Result source, VerifiedOrderingRuntime ordering,
            Map<String, String> output, List<Diagnostic> diagnostics) {
        var faces = VerifiedNumericUnit.EXPORT_PROTOCOLS.stream().map(resource -> VerifiedNumericUnit.verifiedExport(resource, source)).toList();
        var functions = VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d -> VerifiedLanguageFunction.arithmeticName(d.name()))
                .map(d -> VerifiedLanguageFunction.verifiedExport(d, source)).toList();
        var units = Collections.newSetFromMap(new IdentityHashMap<CheckedUnit, Boolean>());
        for (var face : faces) units.add(face.unit());
        for (var function : functions) units.add(function.unit());
        var sites = new ArrayList<Site>();
        var branches = new IdentityHashMap<Branch, LanguageSelectionReport.Binding>();
        var derived = new LinkedHashMap<Slot, String>();
        var slots = new IdentityHashMap<Declaration, Slot>();
        var sourceDigests = new TreeMap<String, String>();
        for (var unit : source.units()) if (units.contains(unit.unit())) {
            var path = unit.unit().sourceName();
            sourceDigests.put(path, Objects.requireNonNull(source.sourceDigests().get(path)));
            for (var retained : unit.selectedDeclarations()) {
                var syntax = retained.declaration();
                var declaration = syntax.getDeclarationModel();
                var slot = allocated(syntax);
                var kind = switch (syntax) {
                    case Tree.InterfaceDefinition ignored -> "owner";
                    case Tree.TypeParameterDeclaration ignored -> "parameter";
                    case Tree.TypeConstraint ignored -> "bound";
                    default -> declaration.isFormal() ? "formal" : "body";
                };
                sites.add(new Site(path, syntax, declaration, kind, slot));
                branches.put(retained.branch(), new LanguageSelectionReport.Binding(slot.owner(), slot.member(), slot.descriptor(),
                        "Checked numeric " + kind));
                if (!kind.equals("bound") && slots.put(declaration, slot) != null)
                    throw new IllegalStateException("Duplicate numeric declaration " + declaration.getQualifiedNameString());
                if (declaration.isDefault()) {
                    var owner = binary((Declaration) declaration.getContainer());
                    var companion = owner + "$impl";
                    derived.putIfAbsent(new Slot(owner, "$ceylon$language$" + owner.substring(PREFIX.length()) + "$impl",
                            "()" + descriptor(companion)), "companion-accessor");
                    derived.putIfAbsent(new Slot(companion, "<init>", "(" + descriptor(owner) + ")V"), "companion-constructor");
                    derived.put(new Slot(owner, slot.member(), slot.descriptor()), "default-forwarder");
                    if (declaration.isActual()) rowRefinement(sites, path, syntax, declaration, slot);
                }
            }
            if (unit.declarations().stream().filter(branch -> branch.disposition() == Disposition.CEYLON)
                    .anyMatch(branch -> !branches.containsKey(branch)) || !unit.selectedRefinements().isEmpty())
                throw new IllegalStateException("Unaccounted checked numeric site in " + path);
        }
        var lowering = new ScalarLowering(diagnostics);
        var protocols = new ArrayList<>(faces);
        VerifiedNumericUnit.RESOURCES.stream().filter(resource -> List.of("Ordinal", "Enumerable").contains(resource.name()))
                .map(resource -> VerifiedNumericUnit.verifiedExport(resource, source)).forEach(protocols::add);
        lowering.registerCheckedNumeric(protocols, ordering.comparable(), ordering.comparison(), true);
        var generated = new TreeMap<String, String>();
        for (var face : faces) {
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
                var api = binary(owner);
                var supplier = "set$" + syntax.getParameterModel().getName();
                sites.add(new Site(face.unit().sourceName(), syntax, syntax.getParameterModel().getModel(), "default-argument",
                        new Slot(api + "$impl", supplier, "(J)Z")));
                derived.put(new Slot(api, supplier, "(J)Z"), "default-argument-forwarder");
                derived.put(new Slot(api, target.getName(), "(J)" + OBJECT), "omitted-argument-overload");
            }
            if (owner.getName().equals("Integral"))
                derived.put(new Slot(binary(owner), "getString", "()Ljava/lang/String;"), "inherited-string-slot");
            generated.putAll(JavaEmitter.emitCheckedNumericInterface(lowered, owner, defaultBit));
        }
        for (var function : functions) {
            var lowered = lowering.lowerExtremum(function);
            if (lowered == null || !diagnostics.isEmpty()) throw new IllegalStateException("Cannot lower checked " + function.declaration().getName() + ": " + diagnostics);
            var slot = slots.get(function.declaration());
            var variable = function.declaration().getTypeParameters().getFirst().getName();
            generated.put(slot.source(), JavaEmitter.emitCheckedNumericHolder(slot.member(), binary(staticBound(function.declaration())),
                    variable, lowered));
        }
        for (var entry : generated.entrySet())
            if (output.putIfAbsent(entry.getKey(), entry.getValue()) != null)
                throw new IllegalStateException("Competing checked numeric writer: " + entry.getKey());
        return new Emission(Collections.unmodifiableMap(branches), List.copyOf(sites), Collections.unmodifiableMap(derived), Map.copyOf(sourceDigests));
    }

    private static void rowRefinement(List<Site> sites, String path, Node syntax, Declaration declaration, Slot slot) {
        sites.add(new Site(path, syntax, declaration.getRefinedDeclaration(), "refines", slot));
    }

    private static Slot allocated(Tree.Declaration syntax) {
        var model = syntax.getDeclarationModel();
        if (model.isToplevel() && model instanceof Function) return Objects.requireNonNull(staticSlot(model));
        if (model instanceof TypeDeclaration) {
            var owner = binary(syntax instanceof Tree.InterfaceDefinition ? model : (Declaration) model.getContainer());
            return new Slot(owner, "<type>", descriptor(owner));
        }
        var member = (TypedDeclaration) model;
        var owner = binary((Declaration) model.getContainer()) + (model.isDefault() ? "$impl" : "");
        var inputs = member instanceof Function function ? function.getFirstParameterList().getParameters().stream()
                .map(parameter -> NumberRuntimeProduct.descriptor(parameter.getType())).toList() : List.<String>of();
        return new Slot(owner, LinkedNumericProtocols.javaName(member),
                "(" + String.join("", inputs) + ")" + NumberRuntimeProduct.descriptor(member.getType()));
    }

    static Declaration staticBound(Declaration member) {
        var unit = member.getUnit();
        if (member == unit.getLanguageModuleDeclaration("plus")) return unit.getLanguageModuleDeclaration("Summable");
        if (member == unit.getLanguageModuleDeclaration("times")) return unit.getLanguageModuleDeclaration("Numeric");
        return null;
    }

    static Slot staticSlot(Declaration member) {
        var bound = staticBound(member);
        if (bound == null) return null;
        var carrier = descriptor(binary(bound));
        return new Slot(binary(member) + "_", member.getName(), "(" + carrier + carrier + ")" + carrier);
    }

    private static String binary(Declaration model) { return PREFIX + model.getName(); }
}
