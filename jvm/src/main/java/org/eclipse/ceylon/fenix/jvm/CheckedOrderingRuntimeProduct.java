package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.file.Path;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Disposition;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedOrderingRuntime;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;

/** Allocates the selected checked ordering family before any of its bodies are lowered. */
final class CheckedOrderingRuntimeProduct {
    static final String BINDINGS = "checked-ordering.tsv";
    private static final String PREFIX = "ceylon.language.";
    private static final String OBJECT = "Ljava/lang/Object;";
    static final String COMPARABLE_OWNER = PREFIX + "Comparable";
    private static final String COMPARABLE = "Lceylon/language/Comparable;";
    private static final String COMPARISON = "Lceylon/language/Comparison;";

    record Slot(String owner, String member, String descriptor) {
        String symbol() { return owner + "." + member; }
        String source() { return owner.replace('.', '/') + ".java"; }
    }

    private record Site(String source, Node syntax, Declaration declaration, String kind, Slot slot) {}

    record Emission(Map<Branch, LanguageSelectionReport.Binding> branches, List<Site> sites,
                    Set<Slot> derived, String characterBindings) {
        String bindings(Path classes) throws IOException {
            var out = new StringBuilder("kind\tsource\tline\tdeclaration\towner\tmember\tdescriptor\n");
            var classFiles = new HashMap<String, ClassModel>();
            for (var site : sites) {
                var slot = site.slot();
                var line = site.syntax().getToken().getLine();
                row(out, site.kind(), site.source(), line, site.declaration().getQualifiedNameString(), slot);
                var method = verify(classes, classFiles, slot);
                if (site.kind().equals("owner") || method != null) {
                    var attributed = method == null ? classFiles.get(slot.owner()) : method;
                    attributed.findAttribute(Attributes.signature()).ifPresent(signature ->
                            row(out, "jvm-signature", site.source(), line, signature.signature().stringValue(), slot));
                }
                if (site.kind().equals("owner")) {
                    var type = (TypeDeclaration) site.declaration();
                    for (var satisfied : type.getSatisfiedTypes())
                        row(out, "satisfaction", site.source(), line, satisfied.asString(), slot);
                    if (type.getCaseTypes() != null) for (var caseType : type.getCaseTypes())
                        row(out, "case-type", site.source(), line, caseType.asString(), slot);
                }
                if (method != null && method.code().isPresent())
                    calls(out, "jvm-call", site.source(), line, slot, method);
                if (site.kind().equals("parameter") || site.kind().equals("bound") || site.kind().equals("owner")) continue;
                var targets = new TreeSet<String>();
                site.syntax().visit(new Visitor() {
                    @Override public void visit(Tree.MemberOrTypeExpression expression) {
                        var target = expression.getDeclaration();
                        if (target != null && !target.isParameter())
                            targets.add(target.getRefinedDeclaration().getQualifiedNameString());
                        super.visit(expression);
                    }
                }.setExceptionHandler((error, node) -> { throw new IllegalStateException("Ordering dependency traversal", error); }));
                for (var target : targets) row(out, "checked-reference", site.source(), line, target, slot);
            }
            for (var slot : derived) {
                row(out, "derived", "", 0, "", slot);
                verify(classes, classFiles, slot);
            }
            for (var name : List.of("Byte", "Character")) {
                var owner = PREFIX + name;
                var type = "Lceylon/language/" + name + ";";
                for (var slot : List.of(new Slot(owner, "neighbour", "(J)" + OBJECT),
                        new Slot(owner, "offset", "(" + OBJECT + ")J"),
                        new Slot(owner, "neighbour", "(J)" + type), new Slot(owner, "offset", "(" + type + ")J")))
                    nativeCalls(out, classes, classFiles, name, slot);
                if (name.equals("Character"))
                    nativeCalls(out, classes, classFiles, name, new Slot(owner, "compare", "(" + OBJECT + ")" + COMPARISON));
            }
            return out.toString();
        }
    }

    static Emission emit(VerifiedOrderingRuntime checked, Map<String, String> output, List<Diagnostic> diagnostics) {
        var sites = new ArrayList<Site>();
        var branches = new IdentityHashMap<Branch, LanguageSelectionReport.Binding>();
        var slots = new IdentityHashMap<Declaration, Slot>();
        var derived = new LinkedHashSet<Slot>();
        for (var unit : checked.units()) {
            String source = unit.unit().sourceName();
            for (var selected : unit.selectedDeclarations()) {
                var branch = selected.branch();
                var syntax = selected.declaration();
                var declaration = syntax.getDeclarationModel();
                var slot = allocate(syntax);
                var kind = switch (syntax) {
                    case Tree.TypeParameterDeclaration ignored -> "parameter";
                    case Tree.TypeConstraint ignored -> "bound";
                    case Tree.InterfaceDefinition ignored -> "owner";
                    case Tree.ClassDefinition ignored -> "owner";
                    case Tree.ObjectDefinition ignored -> "case";
                    default -> declaration.isFormal() ? "formal" : declaration.isDefault() ? "default" : "implementation";
                };
                sites.add(new Site(source, syntax, declaration, kind, slot));
                branches.put(branch, new LanguageSelectionReport.Binding(slot.owner(), slot.member(), slot.descriptor(),
                        "Checked ordering " + kind));
                if (kind.equals("default")) derived.add(new Slot(binary((Declaration) declaration.getContainer()), slot.member(), slot.descriptor()));
                if (syntax instanceof Tree.ObjectDefinition object) {
                    var owner = binary(object.getDeclarationModel()) + "_";
                    derived.add(new Slot(owner, "<init>", "()V"));
                    derived.add(new Slot(owner + "$$holder", "<type>", descriptor(owner + "$$holder")));
                }
                if (!kind.equals("bound") && slots.put(declaration, slot) != null)
                    throw new IllegalStateException("Duplicate checked ordering declaration " + declaration.getQualifiedNameString());
            }
            if (unit.declarations().stream().filter(branch -> branch.disposition() == Disposition.CEYLON)
                    .anyMatch(branch -> !branches.containsKey(branch)))
                throw new IllegalStateException("Incomplete checked ordering attribution for " + source);
            for (var refinement : unit.selectedRefinements()) {
                var root = Objects.requireNonNull(slots.get(refinement.inherited()), "Unallocated ordering refinement root");
                var slot = new Slot(PREFIX + refinement.owner().getName() + "_", root.member(), root.descriptor());
                sites.add(new Site(source, refinement.syntax(), refinement.declaration(), "shortcut", slot));
            }
        }
        derived.add(new Slot(PREFIX + "Comparison", "<init>", "(Ljava/lang/String;)V"));
        for (var owner : List.of("Comparable", "Enumerable")) {
            derived.add(new Slot(PREFIX + owner, "$ceylon$language$" + owner + "$impl", "()Lceylon/language/" + owner + "$impl;"));
            derived.add(new Slot(PREFIX + owner + "$impl", "<init>", "(Lceylon/language/" + owner + ";)V"));
        }

        var generated = new TreeMap<String, String>();
        var lowering = new ScalarLowering(diagnostics);
        var comparison = checked.comparison();
        generated.putAll(JavaEmitter.emitComparison(lowering.lowerComparison(comparison), metadata(comparison.base().getDeclarationModel())));
        var comparable = checked.comparable();
        var model = comparable.declaration().getDeclarationModel();
        generated.putAll(JavaEmitter.emitGenericComparable(Objects.requireNonNull(lowering.lowerComparable(comparable, comparison)),
                model.getTypeParameters().getFirst().getName(), metadata(model)));
        for (var extremum : checked.extrema()) {
            var name = extremum.declaration().getName();
            var slot = slots.get(extremum.declaration());
            generated.put(slot.source(), JavaEmitter.emitExtremum(name, Objects.requireNonNull(lowering.lowerExtremum(extremum)), true));
        }
        var characterBindings = CharacterRuntimeProduct.emit(checked.ordinalProtocols(), generated, true);
        for (var entry : generated.entrySet())
            if (output.putIfAbsent(entry.getKey(), entry.getValue()) != null)
                throw new IllegalStateException("Competing checked ordering writer: " + entry.getKey());
        if (diagnostics.stream().anyMatch(diagnostic -> diagnostic.severity() == Diagnostic.Severity.ERROR))
            throw new IllegalStateException("Cannot lower checked ordering: " + diagnostics);
        return new Emission(Collections.unmodifiableMap(branches), List.copyOf(sites),
                Collections.unmodifiableSet(derived), characterBindings);
    }

    private static Slot allocate(Tree.Declaration syntax) {
        var declaration = syntax.getDeclarationModel();
        if (syntax instanceof Tree.TypeParameterDeclaration || syntax instanceof Tree.TypeConstraint) {
            var owner = binary((Declaration) declaration.getContainer());
            return new Slot(owner, "<type>", descriptor(owner));
        }
        if (syntax instanceof Tree.InterfaceDefinition || syntax instanceof Tree.ClassDefinition) {
            var owner = binary(declaration);
            return new Slot(owner, "<type>", descriptor(owner));
        }
        if (syntax instanceof Tree.ObjectDefinition) {
            var owner = binary(declaration) + "_";
            return new Slot(owner, "get_", "()" + descriptor(owner));
        }
        if (declaration.isToplevel()) return Objects.requireNonNull(staticSlot(declaration));
        var owner = (TypeDeclaration) declaration.getContainer();
        var member = (TypedDeclaration) declaration;
        var binary = binary(owner) + (member.isDefault() ? "$impl" : "");
        var result = erased(owner, member.getType());
        if (member instanceof Function method) {
            var parameters = new StringBuilder("(");
            for (var parameter : method.getFirstParameterList().getParameters())
                parameters.append(erased(owner, parameter.getType()));
            return new Slot(binary, member.getName(), parameters.append(')').append(result).toString());
        }
        return new Slot(binary, SourceLibrarySymbols.getter(member.getName()), "()" + result);
    }

    static Slot staticSlot(Declaration declaration) {
        var name = declaration.getName();
        var owner = switch (name) {
            case "smallest" -> LanguageRuntime.SMALLEST;
            case "largest" -> LanguageRuntime.LARGEST;
            default -> null;
        };
        return owner == null || declaration != declaration.getUnit().getLanguageModuleDeclaration(name) ? null
                : new Slot(owner, name, "(" + COMPARABLE + COMPARABLE + ")" + COMPARABLE);
    }

    private static String erased(TypeDeclaration owner, Type type) {
        var unit = owner.getUnit();
        if (type.getDeclaration() instanceof TypeParameter variable && variable.getContainer() == owner) return OBJECT;
        if (type.isExactly(unit.getBooleanType())) return "Z";
        if (type.isExactly(unit.getIntegerType())) return "J";
        if (type.isExactly(unit.getStringType())) return "Ljava/lang/String;";
        if (type.getDeclaration() == unit.getLanguageModuleDeclaration("Comparison")) return COMPARISON;
        throw new IllegalStateException("Unallocated checked ordering carrier: " + type.asString());
    }

    private static String metadata(TypeDeclaration owner) { return CheckedEmissionRuntimeProduct.checkedTypeMetadata(owner); }
    private static String binary(Declaration owner) { return PREFIX + owner.getName(); }
    private static String descriptor(String owner) { return "L" + owner.replace('.', '/') + ";"; }

    private static void row(StringBuilder out, String kind, String source, int line, String declaration, Slot slot) {
        out.append(kind).append('\t').append(source).append('\t').append(line).append('\t').append(declaration).append('\t')
                .append(slot.owner()).append('\t').append(slot.member()).append('\t').append(slot.descriptor()).append('\n');
    }

    private static MethodModel verify(Path classes, Map<String, ClassModel> files, Slot slot)
            throws IOException {
        var model = files.get(slot.owner());
        if (model == null) {
            model = ClassFile.of().parse(classes.resolve(slot.owner().replace('.', '/') + ".class"));
            if (!model.thisClass().asSymbol().descriptorString().equals(descriptor(slot.owner())))
                throw new IOException("Ordering binary owner differs: " + slot.owner());
            files.put(slot.owner(), model);
        }
        if (slot.member().equals("<type>")) return null;
        return model.methods().stream().filter(method -> method.methodName().equalsString(slot.member())
                && method.methodType().equalsString(slot.descriptor())).findFirst()
                .orElseThrow(() -> new IOException("Missing checked ordering JVM slot: " + slot));
    }

    private static void nativeCalls(StringBuilder out, Path classes, Map<String, ClassModel> files,
            String name, Slot slot) throws IOException {
        var source = "language/runtime/ceylon/language/" + name + ".java";
        row(out, "native-slot", source, 0, name, slot);
        calls(out, "native-call", source, 0, slot, verify(classes, files, slot));
    }

    private static void calls(StringBuilder out, String kind, String source, int line, Slot slot, MethodModel method) {
        for (var instruction : method.code().orElseThrow()) if (instruction instanceof InvokeInstruction call) {
            var owner = call.owner().asInternalName().replace('/', '.');
            var module = owner.startsWith("java.lang.") ? "java.base:" : "";
            row(out, kind, source, line, slot.symbol() + slot.descriptor(),
                    new Slot(module + owner, call.name().stringValue(), call.type().stringValue()));
        }
    }
}
