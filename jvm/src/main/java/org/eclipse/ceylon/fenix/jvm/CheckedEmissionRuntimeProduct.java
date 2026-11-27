package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedDeclaration;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedRefinement;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Checked top-level ownership and emission of the selected small JVM bodies. */
final class CheckedEmissionRuntimeProduct {
    static final List<String> SOURCES = List.of(
            "language/src/ceylon/language/impl/rethrow.ceylon",
            "language/src/ceylon/language/meta/declaration/Variance.ceylon");
    static final String BINDINGS = "checked-emission-bindings.tsv";
    static final String UTIL_EXCERPT = "checked-emission/Util.rethrow.txt";
    static final String UTIL_EXCERPT_SHA256 = "50aa34f5647f8140233fbb2b9c8cf4246d9ba58fa0ec010e8686c56b9c8be88a";
    static final String OMISSIONS = """
            Checked emitter coverage\tSelected throw, enumerated interface and case object syntax are linked; general formals, shapes, expressions and statements remain open.
            Variance source metadata and metamodel\tThe ordered cases and nominal descriptor are emitted. Descriptive annotations and mixed metamodel linkage remain open.
            """;
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String THROW = "(Ljava/lang/Throwable;)V";
    private static final String STRING = "()Ljava/lang/String;";
    private static final String RAISE = "$throwChecked";
    private final Map<Declaration, Owner> owners = new IdentityHashMap<>();
    private final Map<Owner, Map<Declaration, Slot>> members = new IdentityHashMap<>();
    private final Map<Declaration, String> parameters = new IdentityHashMap<>();
    private final Set<String> occupied;
    private final Set<String> slots = new HashSet<>();
    private final Map<Branch, Binding> branches = new IdentityHashMap<>();
    private final Map<String, String> generated = new LinkedHashMap<>();
    private final StringBuilder ledger = new StringBuilder("kind\tsource\tline\tcolumn\tchecked_owner\tdeclaration\tinherited_slot\tjvm_owner\tmember\tdescriptor\n");

    record Emission(Map<Branch, Binding> branches, Map<String, String> sources, String bindings) {}

    private record Owner(UnitResult unit, SelectedDeclaration selected, String pkg, String name) {
        Tree.Declaration syntax() { return selected.declaration(); }
        String binary() { return pkg + "." + name; }
        String path() { return binary().replace('.', '/') + ".java"; }
        String descriptor() { return "L" + binary().replace('.', '/') + ";"; }
        Declaration model() { return syntax().getDeclarationModel(); }
    }

    private record Slot(Owner owner, String name, String descriptor) {}

    private CheckedEmissionRuntimeProduct(Set<String> occupied) { this.occupied = occupied; }

    static Emission emit(VerifiedLanguageSourceSet.Result selection, Collection<Path> staged) throws IOException {
        var product = new CheckedEmissionRuntimeProduct(stagedOwners(staged));
        var allocated = new ArrayList<Owner>();
        for (var path : SOURCES) {
            var unit = SelectedArrayRuntimeProduct.unit(selection, path);
            for (var site : unit.selectedDeclarations()) {
                if (site.branch().topLevel()) allocated.add(product.allocate(unit, site));
            }
        }
        for (var owner : allocated) if (owner.syntax() instanceof Tree.InterfaceDefinition face)
            product.emitInterface(owner, face);
        for (var owner : allocated) switch (owner.syntax()) {
            case Tree.InterfaceDefinition ignored -> { /* Its slots are available to refinements. */ }
            case Tree.MethodDefinition method -> product.emitFunction(owner, method);
            case Tree.ObjectDefinition object -> product.emitObject(owner, object);
            default -> throw failure(owner.syntax(), "unhandled owner form");
        }
        return new Emission(product.branches, product.generated, product.ledger.toString());
    }

    private Owner allocate(UnitResult unit, SelectedDeclaration selected) {
        var syntax = selected.declaration();
        var model = syntax.getDeclarationModel();
        var pkg = model.getUnit().getPackage().getNameAsString();
        boolean type = syntax instanceof Tree.ClassDefinition || syntax instanceof Tree.InterfaceDefinition;
        require(pkg.equals(unit.unit().packageName()) && !pkg.isEmpty()
                && List.of(pkg.split("\\.")).stream().allMatch(part -> SourceLibrarySymbols.name(part, false))
                && SourceLibrarySymbols.name(model.getName(), type), syntax, "checked Java owner name");
        require(model.isShared(), syntax, "selected shared declaration");
        var owner = new Owner(unit, selected, pkg, SourceLibrarySymbols.ownerName(model.getName(), type));
        claimOwner(occupied, owner.binary());
        SourceLibrarySymbols.registerOwner(owners, syntax, owner);
        return owner;
    }

    static Set<String> stagedOwners(Collection<Path> staged) throws IOException {
        var occupied = new HashSet<String>();
        for (var unit : IsolatedJavac.parse(staged)) {
            var pkg = unit.getPackageName();
            if (pkg == null) throw new IOException("Staged Java source has no named package: " + unit.getSourceFile().getName());
            for (var declaration : unit.getTypeDecls()) {
                if (declaration instanceof ClassTree type) claimType(occupied, pkg + ".", type);
            }
        }
        return occupied;
    }

    private static void claimType(Set<String> occupied, String prefix, ClassTree type) {
        var binary = prefix + type.getSimpleName();
        claimOwner(occupied, binary);
        for (var member : type.getMembers()) {
            if (member instanceof ClassTree nested) claimType(occupied, binary + "$", nested);
        }
    }

    static void claimOwner(Set<String> occupied, String binary) {
        // The selected artifact can be built or unpacked on a case-insensitive host.
        if (!occupied.add(SourceLibrarySymbols.ownerKey(binary, true)))
            throw new IllegalStateException("Checked JVM owner path collides: " + binary);
    }

    private void emitFunction(Owner owner, Tree.MethodDefinition method) {
        var model = method.getDeclarationModel();
        require(model.isDeclaredVoid() && model.getTypeParameters().isEmpty() && model.getParameterLists().size() == 1,
                method, "checked monomorphic void method");
        var list = model.getFirstParameterList().getParameters();
        require(list.size() == 1 && !list.getFirst().isDefaulted() && !list.getFirst().isSequenced(), method, "one required parameter");
        var parameter = list.getFirst().getModel();
        require(list.getFirst().getType().getDeclaration() == method.getUnit().getLanguageModuleDeclaration("Throwable")
                && SourceLibrarySymbols.name(parameter.getName(), false), method, "checked Throwable carrier");
        parameters.put(parameter, parameter.getName());
        var statements = method.getBlock().getStatements();
        require(statements.size() == 1 && statements.getFirst() instanceof Tree.Throw, method, "one checked throw statement");
        var throwing = (Tree.Throw) statements.getFirst();
        var expression = throwing.getExpression().getTerm();
        require(expression instanceof Tree.BaseMemberExpression read && parameters.containsKey(read.getDeclaration())
                && read.getDeclaration() == parameter && expression.getTypeModel().isExactly(list.getFirst().getType()),
                throwing, "read of the checked Throwable parameter");
        var slot = slot(owner, model, model.getName(), THROW);
        var helper = slot(owner, null, RAISE, THROW);
        var argument = parameters.get(parameter);
        generated.put(owner.path(), """
                package %s;

                public final class %s {
                    private %s() {}

                    public static void %s(java.lang.Throwable %s) { %s(%s); }

                    @java.lang.SuppressWarnings("unchecked")
                    private static <Failure extends java.lang.Throwable> void %s(java.lang.Throwable failure) throws Failure {
                        throw (Failure) failure;
                    }
                }
                """.formatted(owner.pkg(), owner.name(), owner.name(), slot.name(), argument, helper.name(), argument, helper.name()));
        branch(owner, slot, "Checked void method and Throwable parameter");
        row("statement", owner.unit().unit().sourceName(), throwing, owner, parameter.getQualifiedNameString(), "", slot);
        row("jvm-helper", owner.unit().unit().sourceName(), throwing, owner, "", "", helper);
    }

    private void emitInterface(Owner owner, Tree.InterfaceDefinition syntax) {
        var model = syntax.getDeclarationModel();
        require(model.getTypeParameters().isEmpty() && syntax.getInterfaceBody().getStatements().isEmpty()
                && model.getSatisfiedTypes().isEmpty() && model.getCaseTypes() != null && !model.getCaseTypes().isEmpty(),
                syntax, "closed enumerated interface");
        var cases = model.getCaseTypes().stream().map(type -> owners.get(type.getDeclaration())).toList();
        require(cases.stream().allMatch(item -> item != null && item.syntax() instanceof Tree.ObjectDefinition object
                && item.pkg().equals(owner.pkg()) && object.getAnonymousClass() == object.getDeclarationModel().getType().getDeclaration()
                && object.getAnonymousClass().getSatisfiedTypes().size() == 1
                && object.getAnonymousClass().getSatisfiedTypes().getFirst().getDeclaration() == model)
                && new HashSet<>(cases).size() == cases.size(), syntax, "actual ordered enumerated object cases");
        var inherited = syntax.getUnit().getObjectDeclaration().getDirectMember("string", null, false);
        var render = slot(owner, inherited, SourceLibrarySymbols.getter(inherited.getName()), STRING);
        var descriptor = slot(owner, null, "$TypeDescriptor$", DESCRIPTOR);
        var caseMetadata = cases.stream().map(item -> JavaEmitter.quote(item.model().getQualifiedNameString())).toList();
        generated.put(owner.path(), """
                package %s;

                @org.eclipse.ceylon.compiler.java.metadata.CaseTypes({%s})
                public interface %s {
                    org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor %s =
                            org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor.klass(%s.class);
                    java.lang.String %s();
                }
                """.formatted(owner.pkg(), String.join(", ", caseMetadata), owner.name(), descriptor.name(), owner.name(), render.name()));
        branch(owner, descriptor, "Checked enumerated interface and ordered cases");
        for (var item : cases)
            row("case", owner.unit().unit().sourceName(), syntax.getIdentifier(), owner, item.model().getQualifiedNameString(), "", descriptor);
    }

    private void emitObject(Owner owner, Tree.ObjectDefinition syntax) {
        var model = syntax.getAnonymousClass();
        require(owners.get(model) == owner && model == syntax.getDeclarationModel().getType().getDeclaration()
                && model.getSatisfiedTypes().size() == 1 && syntax.getClassBody().getStatements().size() == 1,
                syntax, "checked anonymous class and value alias");
        var parent = owners.get(model.getSatisfiedTypes().getFirst().getDeclaration());
        require(parent != null && parent.syntax() instanceof Tree.InterfaceDefinition face
                && face.getDeclarationModel().getCaseTypes().stream().anyMatch(type -> type.getDeclaration() == model),
                syntax, "checked direct case owner");
        var refinements = owner.unit().selectedRefinements().stream().filter(site -> site.owner() == model).toList();
        require(refinements.size() == 1 && syntax.getClassBody().getStatements().contains(refinements.getFirst().syntax()),
                syntax, "selected shorthand definition");
        var refinement = refinements.getFirst();
        var inherited = members.get(parent).get(refinement.inherited());
        require(inherited != null && inherited.owner() == parent && refinement.declaration().getRefinedDeclaration() == refinement.inherited()
                && refinement.declaration() instanceof TypedDeclaration typed && typed.getType().isExactly(syntax.getUnit().getStringType())
                && refinement.syntax().getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                && refinement.expression().getTerm() instanceof Tree.StringLiteral literal
                && literal.getTypeModel().isExactly(syntax.getUnit().getStringType()), refinement.syntax(), "checked literal String refinement");
        var literal = (Tree.StringLiteral) refinement.expression().getTerm();
        var getter = slot(owner, refinement.declaration(), inherited.name(), inherited.descriptor());
        var javaText = slot(owner, null, "toString", STRING);
        var singleton = slot(owner, null, "get_", "()" + owner.descriptor());
        claimOwner(occupied, owner.binary() + "$$holder");
        generated.put(owner.path(), """
                package %1$s;

                public final class %2$s implements %3$s {
                    private %2$s() {}
                    public static %2$s %4$s() { return $holder.$value; }

                    private static final class $holder {
                        private static final %2$s $value = new %2$s();
                    }

                    @Override public java.lang.String %5$s() { return %6$s; }
                    @Override public java.lang.String %7$s() { return %5$s(); }
                }
                """.formatted(owner.pkg(), owner.name(), parent.binary(), singleton.name(), getter.name(),
                JavaEmitter.quote(literal.getText()), javaText.name()));
        branch(owner, singleton, "Checked object value and anonymous class share the canonical holder");
        shortcut(owner, refinement, getter);
        row("literal", owner.unit().unit().sourceName(), literal, owner, refinement.declaration().getQualifiedNameString(),
                refinement.inherited().getQualifiedNameString(), getter);
        row("java-render", owner.unit().unit().sourceName(), refinement.syntax(), owner, refinement.declaration().getQualifiedNameString(),
                refinement.inherited().getQualifiedNameString(), javaText);
        ledger.append("holder\t").append(owner.unit().unit().sourceName()).append('\t')
                .append(syntax.getIdentifier().getToken().getLine()).append('\t')
                .append(syntax.getIdentifier().getToken().getCharPositionInLine() + 1).append('\t')
                .append(owner.model().getQualifiedNameString()).append("\t\t\t").append(owner.binary())
                .append("$$holder\t$value\t").append(owner.descriptor()).append('\n');
    }

    private Slot slot(Owner owner, Declaration model, String name, String descriptor) {
        var parameters = descriptor.indexOf(')');
        var signature = owner.binary() + "#" + name + (parameters < 0 ? "" : descriptor.substring(0, parameters + 1));
        require(slots.add(signature), owner.syntax(), "JVM signature collision " + signature);
        var slot = new Slot(owner, name, descriptor);
        if (model != null)
            require(members.computeIfAbsent(owner, ignored -> new IdentityHashMap<>()).putIfAbsent(model, slot) == null, owner.syntax(), "duplicate checked declaration binding");
        return slot;
    }

    private void branch(Owner owner, Slot slot, String attribution) {
        branches.put(owner.selected().branch(), new Binding(owner.binary(), slot.name(), slot.descriptor(), attribution));
        row("declaration", owner.unit().unit().sourceName(), owner.syntax().getIdentifier(), owner,
                owner.model().getQualifiedNameString(), "", slot);
    }

    private void shortcut(Owner owner, SelectedRefinement refinement, Slot slot) {
        row("shortcut-" + refinement.effectiveBackend(), owner.unit().unit().sourceName(), refinement.syntax(), owner,
                refinement.declaration().getQualifiedNameString(), refinement.inherited().getQualifiedNameString(), slot);
    }

    private void row(String kind, String source, Node site, Owner owner, String declaration, String inherited, Slot slot) {
        ledger.append(kind).append('\t').append(source).append('\t').append(site.getToken().getLine()).append('\t')
                .append(site.getToken().getCharPositionInLine() + 1).append('\t').append(owner.model().getQualifiedNameString())
                .append('\t').append(declaration).append('\t').append(inherited).append('\t')
                .append(slot.owner().binary()).append('\t').append(slot.name()).append('\t').append(slot.descriptor()).append('\n');
    }

    static String nativeBinding() {
        return "native\t" + PrimitiveArrayRuntimeProduct.UTIL_UPSTREAM + "\t1582\t5\t\t\t\t"
                + "org.eclipse.ceylon.compiler.java.Util\trethrow\t" + THROW + "\n";
    }

    private static IllegalStateException failure(Node site, String detail) {
        return new IllegalStateException("Unsupported checked JVM emission at " + site.getUnit().getFilename()
                + ":" + site.getToken().getLine() + ": " + detail);
    }

    private static void require(boolean test, Node site, String detail) {
        if (!test) throw failure(site, detail);
    }
}
