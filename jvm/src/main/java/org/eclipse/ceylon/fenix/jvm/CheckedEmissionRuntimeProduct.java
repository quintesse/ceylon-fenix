package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedDeclaration;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedRefinement;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.util.TypePrinter;

/** Checked top-level ownership and emission of the selected small JVM bodies. */
final class CheckedEmissionRuntimeProduct {
    static final List<String> SOURCES = List.of(
            "language/src/ceylon/language/impl/rethrow.ceylon",
            "language/src/ceylon/language/meta/declaration/Variance.ceylon");
    private static final String CORRESPONDENCE = "language/src/ceylon/language/Correspondence.ceylon";
    private static final String GETTABLE = "language/src/ceylon/language/meta/model/Gettable.ceylon";
    private static final String INDEXED = "ceylon.language::IndexedCorrespondenceMutator";
    static final List<String> GENERIC_SOURCES = List.of(CORRESPONDENCE, GETTABLE);
    private static final List<String> ANNOTATION_NAMES = List.of(
            "Annotation", "Annotated", "ConstrainedAnnotation", "OptionalAnnotation", "SequencedAnnotation");
    static final List<String> ANNOTATION_SOURCES = ANNOTATION_NAMES.stream()
            .map(name -> "language/src/ceylon/language/" + name + ".ceylon").toList();
    private static final List<String> STREAM_NAMES = List.of("any", "every", "count");
    static final List<String> STREAM_SOURCES = STREAM_NAMES.stream()
            .map(name -> "language/src/ceylon/language/" + name + ".ceylon").toList();
    private record Root(String source, String qualifiedName) {}
    private static final List<Root> GENERIC_ROOTS = List.of(
            new Root(CORRESPONDENCE, "ceylon.language::CorrespondenceMutator"), new Root(CORRESPONDENCE, INDEXED),
            new Root(CORRESPONDENCE, "ceylon.language::KeyedCorrespondenceMutator"),
            new Root(GETTABLE, "ceylon.language.meta.model::Gettable"));
    static final String BINDINGS = "checked-emission-bindings.tsv";
    static final String GENERIC_BINDINGS = "checked-generic-interface-bindings.tsv";
    static final String ANNOTATION_BINDINGS = "checked-annotation-protocol-bindings.tsv";
    static final String STREAM_BINDINGS = "checked-stream-body-bindings.tsv";
    static final String TYPE_BINDINGS = "checked-type-metamodel-bindings.tsv";
    private static final String MODEL_PACKAGE = "ceylon.language.meta.model";
    private static final String TYPE_OWNER = MODEL_PACKAGE + ".Type";
    private static final String MODEL_INPUT = "language/src/ceylon/language/meta/model/";
    static final List<String> TYPE_INTERFACES = List.of("Type", "UnionType", "IntersectionType", "Functional", "Qualified");
    static final String NOTHING_SOURCE = MODEL_INPUT + "nothingType.ceylon";
    static final List<String> TYPE_SOURCES = java.util.stream.Stream.concat(
            TYPE_INTERFACES.stream().map(name -> MODEL_INPUT + name + ".ceylon"), java.util.stream.Stream.of(NOTHING_SOURCE)).toList();
    static final String UTIL_EXCERPT = "checked-emission/Util.rethrow.txt";
    static final String UTIL_EXCERPT_SHA256 = "50aa34f5647f8140233fbb2b9c8cf4246d9ba58fa0ec010e8686c56b9c8be88a";
    static final String OMISSIONS = """
            Checked emitter coverage\tSelected throw, enumerated interface, case objects and bounded generic formals are linked; general formals, shapes, expressions and statements remain open.
            Variance source metadata and metamodel\tThe ordered cases and nominal descriptor are emitted. Descriptive annotations and mixed metamodel linkage remain open.
            Checked generic interface coverage\tFour full interfaces are linked. Ordinary Correspondence defaults, other owners, class and nested-body lowering, and descriptive annotations remain open.
            Gettable metamodel behavior\tThe checked sealed contract and native-compatible formal signatures are linked. ValueImpl, ValueConstructorImpl, lookup and mutation policy remain open.
            Checked annotation protocol coverage	Five original contracts and native AnnotationBearing are linked. Annotation values, Nonbean and metamodel queries remain open.
            Checked stream body coverage\tOriginal Boolean-stream any, every and count functions are linked. Most predicate-taking Iterable defaults, generic for/else and other control flow remain open.
            """;
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String DESCRIPTOR_TYPE = "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor";
    private static final String THROW = "(Ljava/lang/Throwable;)V";
    private static final String STRING = "()Ljava/lang/String;";
    private static final String RAISE = "$throwChecked";
    private static final String OBJECT = "java.lang.Object";
    private static final String METADATA = "org.eclipse.ceylon.compiler.java.metadata.";
    private static final TypePrinter LOGICAL_TYPE = new TypePrinter(false, true, false, true, false, true, false, false);
    private final Map<Declaration, Owner> owners = new IdentityHashMap<>();
    private final Map<Owner, Map<Declaration, Slot>> members = new IdentityHashMap<>();
    private final Map<Declaration, Map<TypeParameter, SourceLibrarySymbols.TypeVariable>> typeScopes = new IdentityHashMap<>();
    private final StringBuilder annotationLedger = new StringBuilder(
            "kind\tsource\tline\tcolumn\tchecked_owner\tdeclaration\tlogical\tjvm_owner\tmember\tdescriptor\n");
    private final Map<Declaration, String> parameters = new IdentityHashMap<>();
    private final Set<String> occupied;
    private final Set<String> slots = new HashSet<>();
    private final Map<Branch, Binding> branches = new IdentityHashMap<>();
    private final Map<String, String> generated = new LinkedHashMap<>();
    private final StringBuilder ledger = new StringBuilder("kind\tsource\tline\tcolumn\tchecked_owner\tdeclaration\tinherited_slot\tjvm_owner\tmember\tdescriptor\n");
    private final StringBuilder genericLedger = new StringBuilder(
            "kind\tsource\tline\tcolumn\tchecked_owner\tdeclaration\tlogical\tjvm_owner\tmember\tdescriptor\n");
    private final StringBuilder typeLedger = new StringBuilder(
            "kind\tsource\tline\tcolumn\tchecked_owner\tdeclaration\tlogical\tjvm_owner\tmember\tdescriptor\n");
    private final StringBuilder streamLedger = new StringBuilder(
            "kind\tsource\tsource_sha256\tline\tcolumn\tchecked_owner\tdeclaration\tlogical\tjvm_owner\tmember\tdescriptor\n");

    record Emission(Map<Branch, Binding> branches, Map<String, String> sources, String bindings,
                    String genericBindings, String streamBindings, String annotationBindings) {}
    record ArrayRefinement(Tree.ClassDefinition array, Tree.StaticType parent, Tree.MethodDeclaration set, Function formal) {
        String javaParent() {
            var type = parent.getTypeModel();
            return binaryName(type.getDeclaration()) + "<" + type.getTypeArgumentList().getFirst().getDeclaration().getName() + ">";
        }
    }

    private record Owner(UnitResult unit, SelectedDeclaration selected, String pkg, String name) {
        Tree.Declaration syntax() { return selected.declaration(); }
        String binary() { return pkg + "." + name; }
        String path() { return binary().replace('.', '/') + ".java"; }
        String descriptor() { return "L" + binary().replace('.', '/') + ";"; }
        Declaration model() { return syntax().getDeclarationModel(); }
    }

    private record Slot(Owner owner, String name, String descriptor) {}

    private CheckedEmissionRuntimeProduct(Set<String> occupied) { this.occupied = occupied; }

    static Emission emit(VerifiedLanguageSourceSet.Result selection, Collection<Path> staged,
                         ArrayRefinement array, String nativePath) throws IOException {
        return emit(selection, staged, array, nativePath, false);
    }

    static Emission emit(VerifiedLanguageSourceSet.Result selection, Collection<Path> staged,
                         ArrayRefinement array, String nativePath, boolean reifiedVariance) throws IOException {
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
            case Tree.ObjectDefinition object -> {
                product.emitObject(owner, object);
                if (reifiedVariance) product.reifyVariance(owner);
            }
            default -> throw failure(owner.syntax(), "unhandled owner form");
        }
        var generic = new ArrayList<Owner>();
        for (var root : GENERIC_ROOTS) {
            var unit = SelectedArrayRuntimeProduct.unit(selection, root.source());
            generic.add(product.allocate(unit, genericRoot(unit, root.qualifiedName())));
        }
        for (int i = 0; i < ANNOTATION_SOURCES.size(); i++) {
            var unit = SelectedArrayRuntimeProduct.unit(selection, ANNOTATION_SOURCES.get(i));
            generic.add(product.allocate(unit, genericRoot(unit, "ceylon.language::" + ANNOTATION_NAMES.get(i))));
        }
        for (var owner : generic) product.allocateInterfaceVariables(owner);
        for (var owner : generic) product.emitGenericInterface(owner, (Tree.InterfaceDefinition) owner.syntax());
        product.bindArray(array, nativePath);
        for (int i = 0; i < STREAM_SOURCES.size(); i++) {
            var path = STREAM_SOURCES.get(i);
            var unit = SelectedArrayRuntimeProduct.unit(selection, path);
            var name = "ceylon.language::" + STREAM_NAMES.get(i);
            var selected = unit.selectedDeclarations().stream()
                    .filter(site -> site.branch().topLevel() && site.declaration() instanceof Tree.MethodDefinition
                            && site.declaration().getDeclarationModel().getQualifiedNameString().equals(name))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Missing checked stream function " + name));
            product.emitStream(product.allocate(unit, selected), selection.sourceDigests().get(path));
        }
        return new Emission(product.branches, product.generated, product.ledger.toString(), product.genericLedger.toString(),
                product.streamLedger.toString(), product.annotationLedger.toString());
    }

    static Map<String, String> emitRegisteredVariance(VerifiedLanguageSourceSet.Result selection, Collection<Path> staged)
            throws IOException {
        var product = new CheckedEmissionRuntimeProduct(stagedOwners(staged));
        var unit = SelectedArrayRuntimeProduct.unit(selection, SOURCES.getLast());
        var allocated = unit.selectedDeclarations().stream().filter(site -> site.branch().topLevel())
                .map(site -> product.allocate(unit, site)).toList();
        for (var owner : allocated) if (owner.syntax() instanceof Tree.InterfaceDefinition face) product.emitInterface(owner, face);
        for (var owner : allocated) if (owner.syntax() instanceof Tree.ObjectDefinition object) product.emitObject(owner, object);
        for (var owner : allocated) if (owner.syntax() instanceof Tree.ObjectDefinition) product.reifyVariance(owner);
        return product.generated;
    }

    private void reifyVariance(Owner owner) {
        var source = generated.get(owner.path());
        generated.put(owner.path(), EntryTupleMetamodelProduct.reify(source, owner.name(), " {"));
    }

    record TypeEmission(Map<Branch, Binding> branches, Map<String, String> sources, String bindings) {}

    static TypeEmission emitTypeMetamodel(VerifiedLanguageSourceSet.Result selection, Collection<Path> staged) throws IOException {
        var product = new CheckedEmissionRuntimeProduct(stagedOwners(staged));
        var allocated = new ArrayList<Owner>();
        for (var name : TYPE_INTERFACES) {
            var unit = SelectedArrayRuntimeProduct.unit(selection, MODEL_INPUT + name + ".ceylon");
            allocated.add(product.allocate(unit, genericRoot(unit, MODEL_PACKAGE + "::" + name)));
        }
        var unit = SelectedArrayRuntimeProduct.unit(selection, NOTHING_SOURCE);
        var object = product.allocate(unit, unit.selectedDeclarations().stream()
                .filter(site -> site.branch().topLevel() && site.declaration() instanceof Tree.ObjectDefinition
                        && site.declaration().getDeclarationModel().getQualifiedNameString().equals(MODEL_PACKAGE + "::nothingType"))
                .findFirst().orElseThrow());
        for (var owner : allocated) product.allocateInterfaceVariables(owner);
        for (var owner : allocated) product.emitGenericInterface(owner, (Tree.InterfaceDefinition) owner.syntax());
        product.emitTypeObject(object, (Tree.ObjectDefinition) object.syntax(), allocated.getFirst());
        return new TypeEmission(product.branches, product.generated, product.typeLedger.toString());
    }

    private void allocateInterfaceVariables(Owner owner) {
        var syntax = (Tree.InterfaceDefinition) owner.syntax();
        var model = syntax.getDeclarationModel();
        typeScopes.put(model, allocateVariables(syntax, variables(syntax.getTypeParameterList()),
                model.getTypeParameters(), model, owner.binary()));
        for (var statement : syntax.getInterfaceBody().getStatements()) {
            if (statement instanceof Tree.MethodDeclaration formal) {
                var method = formal.getDeclarationModel();
                typeScopes.put(method, allocateVariables(formal, variables(formal.getTypeParameterList()),
                        method.getTypeParameters(), method, owner.binary() + "." + method.getName()));
            }
        }
    }

    private static SelectedDeclaration genericRoot(UnitResult unit, String qualifiedName) {
        return unit.selectedDeclarations().stream()
                .filter(site -> site.branch().topLevel() && site.declaration() instanceof Tree.InterfaceDefinition
                        && site.declaration().getDeclarationModel().getQualifiedNameString().equals(qualifiedName))
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing checked generic root " + qualifiedName));
    }

    private void emitStream(Owner owner, String digest) {
        var syntax = (Tree.MethodDefinition) owner.syntax();
        var stream = CheckedStreamBody.lower(owner.unit().unit().sourceName(), syntax);
        var function = stream.function();
        var slot = slot(owner, owner.model(), function.binding(), stream.descriptor());
        branches.put(owner.selected().branch(), new Binding(owner.binary(), slot.name(), slot.descriptor(), "Checked Boolean stream body"));
        var checked = owner.model().getQualifiedNameString();
        streamRow("body", function.location(), digest, checked, checked, stream.logical(), owner.binary(), slot.name(), slot.descriptor());
        for (var site : stream.sites())
            streamRow(site.kind(), site.at(), digest, checked, site.declaration(), "", site.jvmOwner(), site.member(), site.descriptor());
        generated.put(owner.path(), JavaEmitter.emitCheckedHolder(owner.pkg(), owner.name(), function));
    }

    private void streamRow(String kind, ScalarIr.Location at, String digest, String checked, String declaration,
                           String logical, String owner, String member, String descriptor) {
        streamLedger.append(kind).append('\t').append(at.source()).append('\t').append(digest).append('\t')
                .append(at.line()).append('\t').append(at.column()).append('\t').append(checked).append('\t')
                .append(declaration).append('\t').append(logical).append('\t').append(owner).append('\t')
                .append(member).append('\t').append(descriptor).append('\n');
    }

    static ArrayRefinement arrayRefinement(VerifiedLanguageSourceSet.Result selection) {
        var unit = SelectedArrayRuntimeProduct.unit(selection, CORRESPONDENCE);
        var indexed = (Tree.InterfaceDefinition) genericRoot(unit, INDEXED).declaration();
        var formal = (Function) indexed.getDeclarationModel().getDirectMember("set", null, false);
        var arrayUnit = SelectedArrayRuntimeProduct.unit(selection, SelectedArrayRuntimeProduct.ARRAY_SOURCE);
        var array = (Tree.ClassDefinition) arrayUnit.unit().compilationUnit().getDeclarations().getFirst();
        var model = array.getDeclarationModel();
        var parent = array.getSatisfiedTypes().getTypes().stream()
                .filter(type -> type.getTypeModel().getDeclaration() == indexed.getDeclarationModel())
                .findFirst().orElseThrow(() -> failure(array, "direct checked IndexedCorrespondenceMutator parent"));
        var checkedParent = parent.getTypeModel();
        var set = (Function) model.getDirectMember("set", null, false);
        require(checkedParent.isExactly(indexed.getDeclarationModel().appliedType(null, List.of(model.getTypeParameters().getFirst().getType())))
                && set != null && formal != null && set.isNative() && set.isActual() && formal.isFormal()
                && set.getRefinedDeclaration() == formal, array, "native setter and exact checked parent application");
        var syntax = arrayUnit.selectedDeclarations().stream().map(SelectedDeclaration::declaration)
                .filter(site -> site.getDeclarationModel() == set && site instanceof Tree.MethodDeclaration)
                .findFirst().orElseThrow(() -> failure(array, "checked native setter declaration"));
        return new ArrayRefinement(array, parent, (Tree.MethodDeclaration) syntax, formal);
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
        return new HashSet<>(stagedOwnerSources(staged).keySet());
    }

    record StagedOwner(String binary, Path path) {}

    static Map<String, StagedOwner> stagedOwnerSources(Collection<Path> staged) throws IOException {
        var occupied = new HashSet<String>();
        var sources = new LinkedHashMap<String, StagedOwner>();
        for (var unit : IsolatedJavac.parse(staged)) {
            var pkg = unit.getPackageName();
            if (pkg == null) throw new IOException("Staged Java source has no named package: " + unit.getSourceFile().getName());
            var source = Path.of(unit.getSourceFile().toUri()).toAbsolutePath().normalize();
            for (var declaration : unit.getTypeDecls()) {
                if (declaration instanceof ClassTree type) claimType(occupied, sources, source, pkg + ".", type);
            }
        }
        return sources;
    }

    private static void claimType(Set<String> occupied, Map<String, StagedOwner> sources, Path source, String prefix, ClassTree type) {
        var binary = prefix + type.getSimpleName();
        claimOwner(occupied, binary);
        sources.put(SourceLibrarySymbols.ownerKey(binary, true), new StagedOwner(binary, source));
        for (var member : type.getMembers()) {
            if (member instanceof ClassTree nested) claimType(occupied, sources, source, binary + "$", nested);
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

    private static List<Tree.TypeParameterDeclaration> variables(Tree.TypeParameterList list) {
        return list == null ? List.of() : list.getTypeParameterDeclarations();
    }

    private static Map<TypeParameter, SourceLibrarySymbols.TypeVariable> allocateVariables(Node syntax,
            List<Tree.TypeParameterDeclaration> sites, List<TypeParameter> models, Declaration owner, String scope) {
        var variables = new IdentityHashMap<TypeParameter, SourceLibrarySymbols.TypeVariable>();
        require(sites.size() == models.size(), syntax, "ordered type parameter declarations");
        for (int position = 0; position < sites.size(); position++) {
            var site = sites.get(position);
            var variable = site.getDeclarationModel();
            require(variable == models.get(position) && variable.getDeclaration() == owner
                    && SourceLibrarySymbols.name(variable.getName(), true) && !variable.isTypeConstructor(),
                    site, "checked type parameter identity");
            var variance = variable.isContravariant() ? "IN" : variable.isCovariant() ? "OUT" : "NONE";
            require(variables.put(variable, new SourceLibrarySymbols.TypeVariable(scope, position,
                    variable.getName(), variance)) == null, site, "unique type parameter identity");
        }
        return variables;
    }

    private void emitGenericInterface(Owner owner, Tree.InterfaceDefinition syntax) {
        var model = syntax.getDeclarationModel();
        require(!syntax.getDynamic(), syntax, "checked static interface");
        var variables = typeScopes.get(model);
        var declarations = variables(syntax.getTypeParameterList());
        var text = new StringBuilder("package ").append(owner.pkg()).append(";\n\n");
        var annotations = new ArrayList<String>();
        var variableNames = new ArrayList<String>();
        var variableSlot = new Slot(owner, "@TypeParameters", owner.descriptor());
        var typeSlot = new Slot(owner, "<type>", owner.descriptor());
        genericBranch(owner, owner.syntax(), typeSlot, "interface", model.isSealed() ? "sealed" : "", "Checked complete generic interface");
        for (var declaration : declarations) {
            var variable = declaration.getDeclarationModel();
            var symbol = variables.get(variable);
            validateVariable(declaration, variable, variables);
            annotations.add(variableMetadata(variable, symbol));
            var bounds = variable.getSatisfiedTypes().stream().filter(type -> !type.isObject())
                    .map(type -> javaApplication(declaration, type, variables)).toList();
            variableNames.add(symbol.name() + (bounds.isEmpty() ? "" : " extends " + String.join(" & ", bounds)));
            var defaultType = variable.getDefaultTypeArgument();
            genericBranch(owner, declaration, variableSlot, "type-parameter", symbol.position() + ":" + symbol.variance()
                    + (defaultType == null ? "" : "=" + logical(defaultType)), "Checked type parameter metadata");
        }
        for (var constraint : checkedConstraints(syntax, syntax.getTypeConstraintList(), variables))
            genericBranch(owner, constraint, variableSlot, "constraint",
                    typeMetadata(constraint.getDeclarationModel().getSatisfiedTypes()), "Checked type constraint metadata");
        if (!annotations.isEmpty()) typeParameters(text, "", annotations);

        boolean typeMetamodel = TYPE_SOURCES.contains(owner.unit().unit().sourceName());
        var parentNames = new ArrayList<String>();
        var parents = syntax.getSatisfiedTypes() == null ? List.<Tree.StaticType>of() : syntax.getSatisfiedTypes().getTypes();
        var cases = syntax.getCaseTypes() == null ? List.<Tree.StaticType>of() : syntax.getCaseTypes().getTypes();
        require(parents.size() == model.getSatisfiedTypes().size()
                && cases.size() == (model.getCaseTypes() == null ? 0 : model.getCaseTypes().size())
                && (model.getSelfType() == null || cases.size() == 1), syntax, "complete direct parents and cases");
        for (int i = 0; i < parents.size(); i++) {
            var site = parents.get(i);
            var type = model.getSatisfiedTypes().get(i);
            require(site.getTypeModel().isExactly(type), site, "checked direct parent application");
            if (typeMetamodel && type.getDeclaration() == site.getUnit().getCallableDeclaration()) {
                var arguments = type.getTypeArgumentList();
                require(arguments.size() == 2, site, "checked Callable argument arity");
                var tuple = arguments.getLast();
                require(tuple.getDeclaration() == site.getUnit().getTupleDeclaration()
                        && tuple.getTypeArgumentList().size() == 3 && tuple.getTypeArgumentList().get(2).isEmpty()
                        && tuple.getTypeArgumentList().get(0).isExactly(tuple.getTypeArgumentList().get(1))
                        && variables.containsKey(tuple.getTypeArgumentList().get(0).getDeclaration()),
                        site, "checked unary Callable parent application");
                parentNames.add(binaryName(type.getDeclaration()) + "<" + javaArgument(site, arguments.getFirst(), variables) + ">");
            } else {
                parentNames.add(javaApplication(site, type, variables));
            }
            genericRow("satisfaction", owner, site, type.getDeclaration().getQualifiedNameString(), logical(type), typeSlot);
        }
        for (int i = 0; i < cases.size(); i++) {
            var site = cases.get(i);
            var type = model.getCaseTypes().get(i);
            require(site.getTypeModel().isExactly(type), site, "checked case application");
            if (model.getSelfType() != null) {
                require(type.getDeclaration() instanceof TypeParameter variable
                        && variables.containsKey(variable) && variable.getSelfTypedDeclaration() == model
                        && model.getSelfType().getDeclaration() == variable, site, "checked self case");
                genericRow("self-case", owner, site, type.getDeclaration().getQualifiedNameString(), logical(type), typeSlot);
            } else {
                validateCase(site, type, variables);
                genericRow("case", owner, site, type.getDeclaration().getQualifiedNameString(), logical(type), typeSlot);
            }
        }
        if (!parents.isEmpty()) text.append('@').append(METADATA).append("SatisfiedTypes(").append(typeMetadata(model.getSatisfiedTypes())).append(")\n");
        if (model.getSelfType() != null) text.append('@').append(METADATA).append("CaseTypes(of = ")
                .append(JavaEmitter.quote(model.getSelfType().getDeclaration().getName())).append(")\n");
        else if (!cases.isEmpty()) text.append('@').append(METADATA).append("CaseTypes(").append(typeMetadata(model.getCaseTypes())).append(")\n");
        text.append("public interface ").append(owner.name());
        if (!variableNames.isEmpty()) text.append('<').append(String.join(", ", variableNames)).append('>');
        if (!parentNames.isEmpty()) text.append(" extends ").append(String.join(", ", parentNames));
        text.append(" {\n");
        // Allocate formal slots before bodies can refer to a sibling declaration.
        var defaults = new ArrayList<Tree.MethodDeclaration>();
        for (var statement : syntax.getInterfaceBody().getStatements()) {
            if (typeMetamodel && statement instanceof Tree.AttributeDeclaration attribute) {
                emitTypeAttribute(owner, attribute, variables, text);
            } else if (typeMetamodel && statement instanceof Tree.MethodDeclaration method) {
                if (method.getSpecifierExpression() == null) emitTypeMethod(owner, method, variables, text);
                else defaults.add(method);
            } else {
                require(statement instanceof Tree.MethodDeclaration, statement, "checked formal method declaration");
                emitFormal(owner, (Tree.MethodDeclaration) statement, variables, text);
            }
        }
        for (var method : defaults) emitTypeMethod(owner, method, variables, text);
        generated.put(owner.path(), text.append("}\n").toString());
    }

    private void validateVariable(Tree.TypeParameterDeclaration site, TypeParameter variable,
                                  Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        require(variable.getCaseTypes() == null, site, "supported checked variable metadata");
        var specifier = site.getTypeSpecifier();
        var defaultType = variable.getDefaultTypeArgument();
        require((specifier == null && defaultType == null)
                || (specifier != null && defaultType != null && specifier.getType().getTypeModel().isExactly(defaultType)),
                site, "checked default argument");
        if (defaultType != null) validateCaseArgument(site, defaultType, variables);
    }

    private static List<Tree.TypeConstraint> checkedConstraints(Node site, Tree.TypeConstraintList list,
            Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        var constraints = list == null ? List.<Tree.TypeConstraint>of() : list.getTypeConstraints();
        var seen = Collections.newSetFromMap(new IdentityHashMap<TypeParameter, Boolean>());
        for (var constraint : constraints) {
            var model = constraint.getDeclarationModel();
            var bounds = model.getSatisfiedTypes();
            require(variables.containsKey(model) && seen.add(model) && !bounds.isEmpty()
                    && constraint.getSatisfiedTypes() != null && constraint.getSatisfiedTypes().getTypes().size() == bounds.size(),
                    constraint, "checked explicit bound of the allocated type parameter");
            for (int i = 0; i < bounds.size(); i++)
                require(constraint.getSatisfiedTypes().getTypes().get(i).getTypeModel().isExactly(bounds.get(i)), constraint,
                        "checked syntax and declaration bound");
        }
        require(variables.keySet().stream().allMatch(variable -> variable.getSatisfiedTypes().isEmpty() || seen.contains(variable)),
                site, "complete explicit bounds");
        return constraints;
    }

    static String checkedTypeMetadata(TypeDeclaration owner) {
        var out = new StringBuilder();
        var variables = owner.getTypeParameters();
        if (!variables.isEmpty()) {
            var annotations = new ArrayList<String>();
            for (int position = 0; position < variables.size(); position++) {
                var variable = variables.get(position);
                var variance = variable.isCovariant() ? "OUT" : variable.isContravariant() ? "IN" : "NONE";
                annotations.add(variableMetadata(variable, new SourceLibrarySymbols.TypeVariable(
                        owner.getQualifiedNameString(), position, variable.getName(), variance)));
            }
            typeParameters(out, "", annotations);
        }
        if (!owner.getSatisfiedTypes().isEmpty())
            out.append('@').append(METADATA).append("SatisfiedTypes(").append(typeMetadata(owner.getSatisfiedTypes())).append(")\n");
        if (owner.getSelfType() != null)
            out.append('@').append(METADATA).append("CaseTypes(of = ")
                    .append(JavaEmitter.quote(owner.getSelfType().getDeclaration().getName())).append(")\n");
        else if (owner.getCaseTypes() != null && !owner.getCaseTypes().isEmpty())
            out.append('@').append(METADATA).append("CaseTypes(").append(typeMetadata(owner.getCaseTypes())).append(")\n");
        return out.toString();
    }

    private static String variableMetadata(TypeParameter variable, SourceLibrarySymbols.TypeVariable symbol) {
        var metadata = new StringBuilder("@").append(METADATA).append("TypeParameter(value = ")
                .append(JavaEmitter.quote(symbol.name())).append(", variance = ").append(METADATA).append("Variance.")
                .append(symbol.variance());
        var defaultType = variable.getDefaultTypeArgument();
        if (defaultType != null) metadata.append(", defaultValue = ").append(JavaEmitter.quote(logical(defaultType)));
        if (!variable.getSatisfiedTypes().isEmpty())
            metadata.append(", satisfies = ").append(typeMetadata(variable.getSatisfiedTypes()));
        return metadata.append(')').toString();
    }

    private static void typeParameters(StringBuilder out, String indent, List<String> annotations) {
        out.append(indent).append('@').append(METADATA).append("TypeParameters({")
                .append(String.join(", ", annotations)).append("})\n");
    }

    private void validateCase(Node site, Type type, Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        checkedInterface(site, type);
        for (var argument : type.getTypeArgumentList()) validateCaseArgument(site, argument, variables);
    }

    private void validateCaseArgument(Node site, Type type, Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        if (type.isAnything() || type.isNothing() || type.isObject() || variables.containsKey(type.getDeclaration())) return;
        validateCase(site, type, variables);
    }

    private Owner checkedInterface(Node site, Type type) {
        var declaration = type.getDeclaration();
        var owner = owners.get(declaration);
        var variables = typeScopes.get(declaration);
        require(owner != null && variables != null && type.getQualifyingType() == null
                && type.getTypeArgumentList().size() == variables.size(),
                site, "checked allocated generic interface application");
        return owner;
    }

    private String javaApplication(Node site, Type type, Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        var binary = checkedInterface(site, type).binary();
        var arguments = type.getTypeArgumentList();
        return arguments.isEmpty() ? binary : binary + arguments.stream().map(argument -> javaArgument(site, argument, variables))
                .collect(Collectors.joining(", ", "<", ">"));
    }

    private String javaArgument(Node site, Type type, Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        var variable = variables.get(type.getDeclaration());
        if (variable != null) return variable.name();
        var unit = site.getUnit();
        if (type.isUnion() && type.getCaseTypes().size() == 2 && type.getCaseTypes().stream().anyMatch(Type::isNull)) {
            var nonNull = type.getCaseTypes().stream().filter(member -> !member.isNull()).findFirst().orElseThrow();
            var optional = variables.get(nonNull.getDeclaration());
            require(optional != null, site, "checked optional variable carrier");
            return optional.name();
        }
        if (type.getDeclaration() == unit.getSequentialDeclaration() && type.getTypeArgumentList().size() == 1)
            return binaryName(type.getDeclaration()) + "<" + javaArgument(site, type.getTypeArgumentList().getFirst(), variables) + ">";
        return javaApplication(site, type, variables);
    }

    private void emitFormal(Owner owner, Tree.MethodDeclaration syntax,
                            Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables, StringBuilder text) {
        var model = syntax.getDeclarationModel();
        require(model.getContainer() == owner.model() && model.isShared() && model.isFormal()
                && model.getParameterLists().size() == 1
                && syntax.getSpecifierExpression() == null && SourceLibrarySymbols.name(model.getName(), false),
                syntax, "shared formal member without a body");
        var parameters = model.getFirstParameterList().getParameters();
        var javaName = model.getName();
        if (model.isDeclaredVoid() && parameters.size() == 1 && javaName.startsWith("set") && javaName.length() > 3
                && Character.isUpperCase(javaName.codePointAt(3))) javaName = "$" + javaName;
        var result = carrier(syntax, model.getType(), variables);
        require(!model.isDeclaredVoid() || model.getType().isAnything(), syntax, "logical Anything for declared void");
        if (!javaName.equals(model.getName()))
            text.append("    @").append(METADATA).append("Name(").append(JavaEmitter.quote(model.getName())).append(")\n");
        var methodSites = variables(syntax.getTypeParameterList());
        var methodVariables = typeScopes.get(model);
        var constraints = checkedConstraints(syntax, syntax.getTypeConstraintList(), methodVariables);
        var javaVariables = new ArrayList<String>();
        var inputs = new ArrayList<String>();
        var hidden = new StringBuilder();
        for (var site : methodSites) {
            var variable = site.getDeclarationModel();
            var symbol = methodVariables.get(variable);
            validateVariable(site, variable, methodVariables);
            var checked = syntax.getUnit().getLanguageModuleDeclaration("Annotation");
            require(methodSites.size() == 1 && parameters.isEmpty() && variable.getDefaultTypeArgument() == null
                    && hasAnnotationMethodBound(syntax, variable, checked, constraints),
                    site, "supported reified Annotation formal");
            typeParameters(text, "    ", List.of(variableMetadata(variable, symbol)));
            javaVariables.add(symbol.name() + " extends java.lang.annotation.Annotation");
            hidden.append(DESCRIPTOR);
            inputs.add("@" + METADATA + "Ignore " + DESCRIPTOR_TYPE + " $reified$" + symbol.name());
        }
        text.append("    ").append(typeInfo(result, model.isDeclaredVoid())).append('\n').append("    ");
        if (!javaVariables.isEmpty()) text.append('<').append(String.join(", ", javaVariables)).append("> ");
        text.append(result.javaName()).append(' ').append(javaName).append('(');
        var types = new ArrayList<SourceLibrarySymbols.TypeUse>();
        for (var parameter : parameters) {
            require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getDeclaration() == model
                    && SourceLibrarySymbols.name(parameter.getName(), false), syntax, "required checked formal parameter");
            var type = carrier(syntax, parameter.getType(), variables);
            types.add(type);
            inputs.add(typeInfo(type, false) + " @" + METADATA + "Name(" + JavaEmitter.quote(parameter.getName()) + ") "
                    + type.javaName() + " " + parameter.getName());
        }
        text.append(String.join(", ", inputs)).append(");\n");
        var descriptor = types.stream().map(CheckedEmissionRuntimeProduct::descriptor)
                .collect(Collectors.joining("", "(" + hidden, ")")) + descriptor(result);
        var slot = slot(owner, model, javaName, descriptor);
        genericBranch(owner, syntax, slot, "formal", types.stream().map(SourceLibrarySymbols.TypeUse::logical)
                .collect(Collectors.joining(",", "(", ")->")) + result.logical(), "Checked abstract interface method");
        for (var site : methodSites)
            genericRow("method-type-parameter", owner, site.getIdentifier(), site.getDeclarationModel().getQualifiedNameString(),
                    typeMetadata(site.getDeclarationModel().getSatisfiedTypes()), slot);
        for (var constraint : constraints)
            genericRow("method-constraint", owner, constraint, constraint.getDeclarationModel().getQualifiedNameString(),
                    typeMetadata(constraint.getDeclarationModel().getSatisfiedTypes()), slot);
        if (!javaVariables.isEmpty())
            genericRow("jvm-carrier", owner, syntax.getIdentifier(), model.getQualifiedNameString(),
                    "java.lang.annotation.Annotation with hidden " + DESCRIPTOR_TYPE, slot);
    }

    private SourceLibrarySymbols.TypeUse typeCarrier(Node site, Type type,
                                                     Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        var declaration = type.getDeclaration();
        var allocated = owners.get(declaration);
        if (allocated != null && allocated.binary().equals(TYPE_OWNER)) {
            var argument = type.getTypeArgumentList().getFirst();
            String projected;
            if (argument.isAnything()) projected = "?";
            else if (argument.isNothing()) projected = "java.lang.Void";
            else if (argument.isUnion() || argument.isIntersection()) {
                var members = argument.isUnion() ? argument.getCaseTypes() : argument.getSatisfiedTypes();
                require(members.size() == 2 && members.stream().allMatch(member -> variables.containsKey(member.getDeclaration())),
                        site, "checked composite type variables");
                projected = "?";
            } else {
                var variable = variables.get(argument.getDeclaration());
                require(variable != null, site, "checked Type application argument");
                projected = "? extends " + variable.name();
            }
            return new SourceLibrarySymbols.TypeUse(TYPE_OWNER + "<" + projected + ">", TYPE_OWNER,
                    logical(type), Set.of(TYPE_OWNER));
        }
        var unit = site.getUnit();
        if (declaration == unit.getListDeclaration() || declaration == unit.getSequentialDeclaration()) {
            var element = typeCarrier(site, type.getTypeArgumentList().getFirst(), variables);
            require(element.erasure().equals(TYPE_OWNER), site, "checked collection of closed types");
            var binary = binaryName(declaration);
            return new SourceLibrarySymbols.TypeUse(binary + "<? extends " + element.javaName() + ">", binary,
                    logical(type), Set.of(binary, TYPE_OWNER));
        }
        return carrier(site, type, variables);
    }

    private static String typeDescriptor(SourceLibrarySymbols.TypeUse type) {
        return switch (type.erasure()) {
            case "long", "boolean", OBJECT -> descriptor(type);
            default -> "L" + type.erasure().replace('.', '/') + ";";
        };
    }

    private void emitTypeAttribute(Owner owner, Tree.AttributeDeclaration syntax,
            Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables, StringBuilder text) {
        var model = syntax.getDeclarationModel();
        require(model.getContainer() == owner.model() && model.isShared() && model.isFormal()
                && syntax.getSpecifierOrInitializerExpression() == null, syntax, "checked formal metamodel getter");
        var carrier = typeCarrier(syntax, model.getType(), variables);
        var slot = slot(owner, model, SourceLibrarySymbols.getter(model.getName()), "()" + typeDescriptor(carrier));
        text.append("    ").append(typeInfo(carrier, false)).append("\n    ").append(carrier.javaName())
                .append(' ').append(slot.name()).append("();\n");
        genericBranch(owner, syntax, slot, "formal-getter", carrier.logical(), "Checked abstract getter");
    }

    private void emitTypeMethod(Owner owner, Tree.MethodDeclaration syntax,
            Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables, StringBuilder text) {
        var model = syntax.getDeclarationModel();
        var specifier = syntax.getSpecifierExpression();
        boolean actual = owner.syntax() instanceof Tree.ObjectDefinition;
        require(model.isShared() && (actual ? model.isActual() : specifier == null ? model.isFormal() : model.isDefault())
                && model.getParameterLists().size() == 1 && !model.isDeclaredVoid()
                && (specifier == null || specifier instanceof Tree.LazySpecifierExpression),
                syntax, "checked formal, default or actual metamodel method");
        var combined = new IdentityHashMap<>(variables);
        var methodSites = variables(syntax.getTypeParameterList());
        var methodVariables = typeScopes.get(model);
        combined.putAll(methodVariables);
        var constraints = checkedConstraints(syntax, syntax.getTypeConstraintList(), methodVariables);
        var javaVariables = new ArrayList<String>();
        var annotations = new ArrayList<String>();
        var inputs = new ArrayList<String>();
        var descriptor = new StringBuilder("(");
        for (var site : methodSites) {
            var variable = site.getDeclarationModel();
            var symbol = methodVariables.get(variable);
            validateVariable(site, variable, combined);
            require(constraints.isEmpty() && variable.getDefaultTypeArgument() == null, site,
                    "unbounded reified metamodel method variable");
            javaVariables.add(symbol.name());
            annotations.add(variableMetadata(variable, symbol));
            inputs.add("@" + METADATA + "Ignore " + DESCRIPTOR_TYPE + " $reified$" + symbol.name());
            descriptor.append(DESCRIPTOR);
        }
        if (!annotations.isEmpty()) typeParameters(text, "    ", annotations);
        var result = typeCarrier(syntax, model.getType(), combined);
        if (actual) text.append("    @Override\n");
        text.append("    ").append(typeInfo(result, false)).append("\n    ");
        if (specifier != null) text.append(actual ? "public " : "default ");
        if (!javaVariables.isEmpty()) text.append('<').append(String.join(", ", javaVariables)).append("> ");
        text.append(result.javaName()).append(' ').append(model.getName()).append('(');
        var parameters = model.getFirstParameterList().getParameters();
        for (var parameter : parameters) {
            require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getDeclaration() == model
                    && SourceLibrarySymbols.name(parameter.getName(), false), syntax, "checked required metamodel parameter");
            var type = typeCarrier(syntax, parameter.getType(), combined);
            descriptor.append(typeDescriptor(type));
            inputs.add(typeInfo(type, false) + " @" + METADATA + "Name(" + JavaEmitter.quote(parameter.getName())
                    + ") " + type.javaName() + " " + parameter.getName());
        }
        text.append(String.join(", ", inputs)).append(')');
        var slot = slot(owner, model, model.getName(), descriptor.append(')').append(typeDescriptor(result)).toString());
        if (specifier == null) text.append(";\n");
        else text.append(" { return ").append(typeBody(owner, specifier.getExpression().getTerm(), parameters))
                .append("; }\n");
        var form = actual ? "actual" : specifier == null ? "formal" : "default";
        genericBranch(owner, syntax, slot, form, logical(model.getType()), "Checked metamodel " + form);
        for (var site : methodSites)
            genericRow("reified-method-parameter", owner, site.getIdentifier(), site.getDeclarationModel().getQualifiedNameString(),
                    "leading " + DESCRIPTOR_TYPE, slot);
        if (actual) {
            var inherited = model.getRefinedDeclaration();
            require(inherited != model && typeSlot(inherited) != null
                    && typeSlot(inherited).descriptor().equals(slot.descriptor()), syntax, "checked metamodel method refinement");
            genericRow("refinement", owner, syntax.getIdentifier(), inherited.getQualifiedNameString(), result.logical(), slot);
        }
    }

    private Slot typeSlot(Declaration declaration) {
        var owner = owners.get(declaration.getContainer());
        return members.getOrDefault(owner, Map.of()).get(declaration);
    }

    private String typeBody(Owner owner, Tree.Term term, List<org.eclipse.ceylon.model.typechecker.model.Parameter> parameters) {
        return switch (term) {
            case Tree.StringLiteral literal -> JavaEmitter.quote(literal.getText());
            case Tree.This self -> {
                require(self.getTypeModel().getDeclaration() == (owner.syntax() instanceof Tree.ObjectDefinition object
                        ? object.getAnonymousClass() : owner.model()), self, "checked metamodel receiver");
                yield "this";
            }
            case Tree.BaseMemberExpression reference -> {
                var target = reference.getDeclaration();
                var unit = term.getUnit();
                if (target == unit.getLanguageModuleDeclaration("true")) yield "true";
                if (target == unit.getLanguageModuleDeclaration("false")) yield "false";
                if (target == owner.model() && owner.syntax() instanceof Tree.ObjectDefinition) yield "get_()";
                yield parameters.stream().filter(parameter -> target == parameter.getModel()).findFirst()
                        .map(org.eclipse.ceylon.model.typechecker.model.Parameter::getName)
                        .orElseThrow(() -> failure(reference, "checked metamodel parameter reference"));
            }
            case Tree.EqualOp equal -> typeBody(owner, equal.getLeftTerm(), parameters) + ".equals("
                    + typeBody(owner, equal.getRightTerm(), parameters) + ")";
            case Tree.InvocationExpression invocation -> {
                require(invocation.getPrimary() instanceof Tree.MemberOrTypeExpression
                        && invocation.getPositionalArgumentList() != null && invocation.getNamedArgumentList() == null,
                        invocation, "checked positional metamodel call");
                var member = (Tree.MemberOrTypeExpression) invocation.getPrimary();
                var declaration = member.getDeclaration();
                var target = typeSlot(declaration);
                if (target == null) target = typeSlot(declaration.getRefinedDeclaration());
                require(target != null && declaration.getName().equals(target.name()), member, "checked metamodel method target");
                var receiver = member instanceof Tree.QualifiedMemberExpression qualified
                        ? typeBody(owner, qualified.getPrimary(), parameters) + "." : "this.";
                var arguments = invocation.getPositionalArgumentList().getPositionalArguments().stream().map(argument -> {
                    require(argument instanceof Tree.ListedArgument, argument, "checked metamodel positional value");
                    return typeBody(owner, ((Tree.ListedArgument) argument).getExpression().getTerm(), parameters);
                }).collect(Collectors.joining(", "));
                yield receiver + target.name() + "(" + arguments + ")";
            }
            default -> throw failure(term, "unsupported checked metamodel body");
        };
    }

    private void emitTypeObject(Owner owner, Tree.ObjectDefinition syntax, Owner parent) {
        var model = syntax.getAnonymousClass();
        require(owners.get(model) == owner && model.getSatisfiedTypes().size() == 1
                && model.getSatisfiedTypes().getFirst().getDeclaration() == parent.model()
                && model.getSatisfiedTypes().getFirst().getTypeArgumentList().getFirst().isNothing(),
                syntax, "checked metamodel bottom object parent");
        var accessor = slot(owner, null, "get_", "()" + owner.descriptor());
        var holder = owner.binary() + "$$holder";
        claimOwner(occupied, holder);
        genericBranch(owner, syntax, accessor, "object", logical(model.getSatisfiedTypes().getFirst()), "Checked bottom singleton");
        var start = syntax.getIdentifier().getToken();
        interfaceRow(typeLedger, "holder", owner.unit().unit().sourceName(), start.getLine(), start.getCharPositionInLine() + 1,
                owner.model().getQualifiedNameString(), model.getQualifiedNameString(), owner.descriptor(), holder, "$value", owner.descriptor());
        var text = new StringBuilder("package ").append(owner.pkg()).append(";\n\n")
                .append(checkedTypeMetadata(model))
                .append("public final class ").append(owner.name()).append(" implements ").append(parent.binary())
                .append("<java.lang.Void> {\n    private ").append(owner.name()).append("() {}\n")
                .append("    public static ").append(owner.name()).append(" get_() { return $holder.$value; }\n")
                .append("    private static final class $holder {\n        private static final ").append(owner.name())
                .append(" $value = new ").append(owner.name()).append("();\n    }\n");
        var refinements = owner.unit().selectedRefinements().stream().filter(site -> site.owner() == model).toList();
        require(refinements.size() == 5 && syntax.getClassBody().getStatements().size() == 7,
                syntax, "complete checked bottom singleton body");
        // Allocate every shortcut first, to keep references in their canonical declaration order.
        for (var refinement : refinements) {
            var inherited = typeSlot(refinement.inherited());
            var typed = (TypedDeclaration) refinement.declaration();
            boolean string = typed.getType().isExactly(syntax.getUnit().getStringType());
            require(refinement.syntax().getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                    && (inherited != null || string && refinement.inherited() == syntax.getUnit().getObjectDeclaration()
                            .getDirectMember("string", null, false)), refinement.syntax(), "checked bottom refinement target");
            if (!string) slot(owner, typed, inherited.name(), inherited.descriptor());
            else slot(owner, typed, "getString", STRING);
        }
        for (var refinement : refinements) {
            var declaration = (TypedDeclaration) refinement.declaration();
            var slot = typeSlot(declaration);
            if (declaration instanceof Function function) {
                var parameters = function.getFirstParameterList().getParameters();
                var inputs = parameters.stream().map(parameter -> {
                    var carrier = typeCarrier(refinement.syntax(), parameter.getType(), Map.of());
                    return typeInfo(carrier, false) + " @" + METADATA + "Name(" + JavaEmitter.quote(parameter.getName()) + ") "
                            + carrier.javaName() + " " + parameter.getName();
                }).collect(Collectors.joining(", "));
                var output = typeCarrier(refinement.syntax(), declaration.getType(), Map.of());
                text.append("    @Override ").append(typeInfo(output, false)).append(" public boolean ")
                        .append(slot.name()).append('(').append(inputs)
                        .append(") { return ").append(typeBody(owner, refinement.expression().getTerm(), parameters)).append("; }\n");
            } else {
                text.append("    public java.lang.String ").append(slot.name()).append("() { return ")
                        .append(typeBody(owner, refinement.expression().getTerm(), List.of())).append("; }\n")
                        .append("    @Override public java.lang.String toString() { return ").append(slot.name()).append("(); }\n");
            }
            genericRow("shortcut", owner, refinement.syntax(), refinement.inherited().getQualifiedNameString(),
                    logical(declaration.getType()), slot);
        }
        for (var statement : syntax.getClassBody().getStatements()) {
            if (statement instanceof Tree.MethodDeclaration method) {
                var declaration = method.getDeclarationModel();
                typeScopes.put(declaration, allocateVariables(method, variables(method.getTypeParameterList()),
                        declaration.getTypeParameters(), declaration, owner.binary() + "." + declaration.getName()));
                emitTypeMethod(owner, method, Map.of(), text);
            } else {
                require(refinements.stream().anyMatch(site -> site.syntax() == statement), statement, "checked bottom object member");
            }
        }
        generated.put(owner.path(), EntryTupleMetamodelProduct.reify(text.append("}\n").toString(),
                owner.name(), "<java.lang.Void> {"));
    }

    private boolean hasAnnotationMethodBound(Tree.MethodDeclaration syntax, TypeParameter variable, Declaration checked,
                                              List<Tree.TypeConstraint> constraints) {
        var owner = owners.get(syntax.getDeclarationModel().getContainer());
        return owner != null && owner.model() == syntax.getUnit().getLanguageModuleDeclaration("Annotated")
                && syntax.getDeclarationModel().getName().equals("annotated")
                && syntax.getDeclarationModel().getType().getDeclaration() == syntax.getUnit().getBooleanDeclaration()
                && variable.getSatisfiedTypes().size() == 1 && variable.getSatisfiedTypes().getFirst().getDeclaration() == checked
                && constraints.getFirst().getSatisfiedTypes().getTypes().getFirst() instanceof Tree.BaseType alias
                && alias.getIdentifier().getText().equals("AnnotationType")
                && alias.getDeclarationModel() == checked;
    }

    private static SourceLibrarySymbols.TypeUse carrier(Node site, Type type,
                                                        Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        var variable = variables.get(type.getDeclaration());
        var logical = logical(type);
        if (variable != null) return new SourceLibrarySymbols.TypeUse(variable.name(), OBJECT, logical, Set.of(OBJECT));
        if (type.isAnything() || type.isObject()) return new SourceLibrarySymbols.TypeUse(OBJECT, OBJECT, logical, Set.of(OBJECT));
        if (type.getDeclaration() == site.getUnit().getIntegerDeclaration())
            return new SourceLibrarySymbols.TypeUse("long", "long", logical, Set.of());
        if (type.getDeclaration() == site.getUnit().getBooleanDeclaration())
            return new SourceLibrarySymbols.TypeUse("boolean", "boolean", logical, Set.of());
        throw failure(site, "unresolved checked carrier " + logical);
    }

    private static String descriptor(SourceLibrarySymbols.TypeUse type) {
        return switch (type.erasure()) {
            case "long" -> "J";
            case "boolean" -> "Z";
            case OBJECT -> "Ljava/lang/Object;";
            default -> throw new IllegalStateException("Unsupported checked carrier erasure: " + type.erasure());
        };
    }

    private static String typeInfo(SourceLibrarySymbols.TypeUse type, boolean declaredVoid) {
        return "@" + METADATA + "TypeInfo(value = " + JavaEmitter.quote(type.logical())
                + (declaredVoid ? ", declaredVoid = true)" : ")");
    }

    private static String typeMetadata(List<Type> types) {
        return types.stream().map(type -> JavaEmitter.quote(logical(type))).collect(Collectors.joining(", ", "{", "}"));
    }

    private static String logical(Type type) { return LOGICAL_TYPE.print(type, null); }

    private static String binaryName(Declaration model) {
        return model.getUnit().getPackage().getNameAsString() + "." + SourceLibrarySymbols.ownerName(model.getName(), true);
    }

    private void genericBranch(Owner owner, Tree.Declaration syntax, Slot slot, String kind, String logical, String attribution) {
        var selected = owner.unit().selectedDeclarations().stream().filter(site -> site.declaration() == syntax)
                .findFirst().orElseThrow(() -> failure(syntax, "selected checked generic branch"));
        require(branches.putIfAbsent(selected.branch(), new Binding(owner.binary(), slot.name(), slot.descriptor(), attribution))
                == null, syntax, "unique checked generic branch");
        genericRow(kind, owner, syntax.getIdentifier(), syntax.getDeclarationModel().getQualifiedNameString(), logical, slot);
    }

    private void genericRow(String kind, Owner owner, Node site, String declaration, String logical, Slot slot) {
        var source = owner.unit().unit().sourceName();
        var ledger = TYPE_SOURCES.contains(source) ? typeLedger : ANNOTATION_SOURCES.contains(source) ? annotationLedger : genericLedger;
        interfaceRow(ledger, kind, source, site.getToken().getLine(), site.getToken().getCharPositionInLine() + 1,
                owner.model().getQualifiedNameString(), declaration, logical, owner.binary(), slot.name(), slot.descriptor());
    }

    private void bindArray(ArrayRefinement array, String nativePath) {
        var owner = owners.get(array.parent().getTypeModel().getDeclaration());
        var slot = members.getOrDefault(owner, Map.of()).get(array.formal());
        require(slot != null && slot.name().equals("set") && slot.descriptor().equals(SelectedArrayRuntimeProduct.SET),
                array.parent(), "checked abstract slot must match the existing native Array setter");
        var checkedOwner = array.array().getDeclarationModel().getQualifiedNameString();
        var binary = binaryName(array.array().getDeclarationModel());
        var source = SelectedArrayRuntimeProduct.ARRAY_SOURCE;
        var type = logical(array.parent().getTypeModel());
        var formal = array.formal().getQualifiedNameString();
        genericRow("native-satisfaction", source, array.parent().getToken().getLine(),
                array.parent().getToken().getCharPositionInLine() + 1, checkedOwner,
                owner.model().getQualifiedNameString(), type, binary, "<type>", "L" + binary.replace('.', '/') + ";");
        var setter = array.set().getIdentifier().getToken();
        genericRow("native-refinement", source, setter.getLine(), setter.getCharPositionInLine() + 1,
                checkedOwner, array.set().getDeclarationModel().getQualifiedNameString(),
                formal, binary, slot.name(), slot.descriptor());
        genericRow("native-parent", nativePath, 70, 9, checkedOwner, owner.model().getQualifiedNameString(),
                type, binary, "<type>", "L" + binary.replace('.', '/') + ";");
        genericRow("native-member", nativePath, 1403, 5, checkedOwner, array.set().getDeclarationModel().getQualifiedNameString(),
                formal, binary, slot.name(), slot.descriptor());
    }

    private void genericRow(String kind, String source, int line, int column, String owner, String declaration,
                            String logical, String binary, String member, String descriptor) {
        interfaceRow(genericLedger, kind, source, line, column, owner, declaration, logical, binary, member, descriptor);
    }

    private static void interfaceRow(StringBuilder ledger, String kind, String source, int line, int column, String owner,
                                     String declaration, String logical, String binary, String member, String descriptor) {
        ledger.append(kind).append('\t').append(source).append('\t').append(line).append('\t').append(column)
                .append('\t').append(owner).append('\t').append(declaration).append('\t').append(logical).append('\t')
                .append(binary).append('\t').append(member).append('\t').append(descriptor).append('\n');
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
