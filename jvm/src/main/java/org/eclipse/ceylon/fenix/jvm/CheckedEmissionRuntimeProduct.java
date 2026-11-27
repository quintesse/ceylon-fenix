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
    static final String STREAM_BINDINGS = "checked-stream-body-bindings.tsv";
    static final String UTIL_EXCERPT = "checked-emission/Util.rethrow.txt";
    static final String UTIL_EXCERPT_SHA256 = "50aa34f5647f8140233fbb2b9c8cf4246d9ba58fa0ec010e8686c56b9c8be88a";
    static final String OMISSIONS = """
            Checked emitter coverage\tSelected throw, enumerated interface, case objects and bounded generic formals are linked; general formals, shapes, expressions and statements remain open.
            Variance source metadata and metamodel\tThe ordered cases and nominal descriptor are emitted. Descriptive annotations and mixed metamodel linkage remain open.
            Checked generic interface coverage\tFour full interfaces are linked. Ordinary Correspondence defaults, other owners, class and nested-body lowering, and descriptive annotations remain open.
            Gettable metamodel behavior\tThe checked sealed contract and native-compatible formal signatures are linked. ValueImpl, ValueConstructorImpl, lookup and mutation policy remain open.
            Checked stream body coverage\tOriginal Boolean-stream any, every and count functions are linked. Predicate-taking Iterable defaults, for/else and other control flow remain open.
            """;
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String THROW = "(Ljava/lang/Throwable;)V";
    private static final String STRING = "()Ljava/lang/String;";
    private static final String RAISE = "$throwChecked";
    private static final String OBJECT = "java.lang.Object";
    private static final String METADATA = "org.eclipse.ceylon.compiler.java.metadata.";
    private static final TypePrinter LOGICAL_TYPE = new TypePrinter(false, true, false, true, false, true, false, false);
    private final Map<Declaration, Owner> owners = new IdentityHashMap<>();
    private final Map<Owner, Map<Declaration, Slot>> members = new IdentityHashMap<>();
    private final Map<Declaration, String> parameters = new IdentityHashMap<>();
    private final Set<String> occupied;
    private final Set<String> slots = new HashSet<>();
    private final Map<Branch, Binding> branches = new IdentityHashMap<>();
    private final Map<String, String> generated = new LinkedHashMap<>();
    private final StringBuilder ledger = new StringBuilder("kind\tsource\tline\tcolumn\tchecked_owner\tdeclaration\tinherited_slot\tjvm_owner\tmember\tdescriptor\n");
    private final StringBuilder genericLedger = new StringBuilder(
            "kind\tsource\tline\tcolumn\tchecked_owner\tdeclaration\tlogical\tjvm_owner\tmember\tdescriptor\n");
    private final StringBuilder streamLedger = new StringBuilder(
            "kind\tsource\tsource_sha256\tline\tcolumn\tchecked_owner\tdeclaration\tlogical\tjvm_owner\tmember\tdescriptor\n");

    record Emission(Map<Branch, Binding> branches, Map<String, String> sources, String bindings,
                    String genericBindings, String streamBindings) {}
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
        var generic = new ArrayList<Owner>();
        for (var root : GENERIC_ROOTS) {
            var unit = SelectedArrayRuntimeProduct.unit(selection, root.source());
            generic.add(product.allocate(unit, genericRoot(unit, root.qualifiedName())));
        }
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
                product.streamLedger.toString());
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

    private void emitGenericInterface(Owner owner, Tree.InterfaceDefinition syntax) {
        var model = syntax.getDeclarationModel();
        require(!syntax.getDynamic() && syntax.getTypeParameterList() != null, syntax, "checked generic interface");
        var variables = new IdentityHashMap<TypeParameter, SourceLibrarySymbols.TypeVariable>();
        var declarations = syntax.getTypeParameterList().getTypeParameterDeclarations();
        require(declarations.size() == model.getTypeParameters().size(), syntax, "ordered type parameter declarations");
        for (var declaration : declarations) {
            var variable = declaration.getDeclarationModel();
            var position = variables.size();
            require(variable == model.getTypeParameters().get(position) && variable.getDeclaration() == model
                    && SourceLibrarySymbols.name(variable.getName(), true) && !variable.isTypeConstructor(),
                    declaration, "checked type parameter identity");
            var variance = variable.isContravariant() ? "IN" : variable.isCovariant() ? "OUT" : "NONE";
            variables.put(variable, new SourceLibrarySymbols.TypeVariable(owner.binary(), position, variable.getName(), variance));
        }
        var text = new StringBuilder("package ").append(owner.pkg()).append(";\n\n");
        var annotations = new ArrayList<String>();
        var variableSlot = new Slot(owner, "@TypeParameters", owner.descriptor());
        var typeSlot = new Slot(owner, "<type>", owner.descriptor());
        genericBranch(owner, owner.syntax(), typeSlot, "interface", model.isSealed() ? "sealed" : "", "Checked complete generic interface");
        for (var declaration : declarations) {
            var variable = declaration.getDeclarationModel();
            var symbol = variables.get(variable);
            var defaultType = variable.getDefaultTypeArgument();
            require((defaultType == null || defaultType.isAnything() || defaultType.isNothing())
                    && variable.getCaseTypes() == null
                    && variable.getSatisfiedTypes().stream().allMatch(Type::isObject), declaration, "supported checked variable metadata");
            var metadata = new StringBuilder("@").append(METADATA).append("TypeParameter(value = ")
                    .append(JavaEmitter.quote(symbol.name())).append(", variance = ").append(METADATA).append("Variance.")
                    .append(symbol.variance());
            if (defaultType != null) metadata.append(", defaultValue = ").append(JavaEmitter.quote(logical(defaultType)));
            if (!variable.getSatisfiedTypes().isEmpty())
                metadata.append(", satisfies = ").append(typeMetadata(variable.getSatisfiedTypes()));
            annotations.add(metadata.append(')').toString());
            genericBranch(owner, declaration, variableSlot, "type-parameter", symbol.position() + ":" + symbol.variance()
                    + (defaultType == null ? "" : "=" + logical(defaultType)), "Checked type parameter metadata");
        }
        if (syntax.getTypeConstraintList() != null) for (var constraint : syntax.getTypeConstraintList().getTypeConstraints()) {
            var variable = constraint.getDeclarationModel();
            require(variables.containsKey(variable) && !variable.getSatisfiedTypes().isEmpty(),
                    constraint, "checked explicit bound of the allocated type parameter");
            genericBranch(owner, constraint, variableSlot, "constraint", typeMetadata(variable.getSatisfiedTypes()), "Checked type constraint metadata");
        }
        text.append('@').append(METADATA).append("TypeParameters({").append(String.join(", ", annotations)).append("})\n");
        var parentNames = new ArrayList<String>();
        var parents = syntax.getSatisfiedTypes() == null ? List.<Tree.StaticType>of() : syntax.getSatisfiedTypes().getTypes();
        var cases = syntax.getCaseTypes() == null ? List.<Tree.StaticType>of() : syntax.getCaseTypes().getTypes();
        require(parents.size() == model.getSatisfiedTypes().size()
                && cases.size() == (model.getCaseTypes() == null ? 0 : model.getCaseTypes().size()), syntax, "complete direct parents and cases");
        for (int i = 0; i < parents.size(); i++) {
            var site = parents.get(i);
            var type = model.getSatisfiedTypes().get(i);
            var parent = checkedApplication(site, type, variables, false);
            var arguments = type.getTypeArgumentList().stream().map(argument -> variables.get(argument.getDeclaration()).name()).toList();
            parentNames.add(parent.binary() + "<" + String.join(", ", arguments) + ">");
            genericRow("satisfaction", owner, site, parent.model().getQualifiedNameString(), logical(type), typeSlot);
        }
        for (int i = 0; i < cases.size(); i++) {
            var site = cases.get(i);
            var type = model.getCaseTypes().get(i);
            var alternative = checkedApplication(site, type, variables, true);
            genericRow("case", owner, site, alternative.model().getQualifiedNameString(), logical(type), typeSlot);
        }
        if (!parents.isEmpty()) text.append('@').append(METADATA).append("SatisfiedTypes(").append(typeMetadata(model.getSatisfiedTypes())).append(")\n");
        if (!cases.isEmpty()) text.append('@').append(METADATA).append("CaseTypes(").append(typeMetadata(model.getCaseTypes())).append(")\n");
        text.append("public interface ").append(owner.name()).append('<').append(declarations.stream()
                .map(declaration -> variables.get(declaration.getDeclarationModel()).name()).collect(Collectors.joining(", "))).append('>');
        if (!parentNames.isEmpty()) text.append(" extends ").append(String.join(", ", parentNames));
        text.append(" {\n");
        for (var statement : syntax.getInterfaceBody().getStatements()) {
            require(statement instanceof Tree.MethodDeclaration, statement, "checked formal method declaration");
            emitFormal(owner, (Tree.MethodDeclaration) statement, variables, text);
        }
        generated.put(owner.path(), text.append("}\n").toString());
    }

    private Owner checkedApplication(Tree.StaticType site, Type type,
                                     Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables, boolean logicalCases) {
        var target = owners.get(type.getDeclaration());
        require(site.getTypeModel().isExactly(type) && target != null && target.syntax() instanceof Tree.InterfaceDefinition
                && !type.getTypeArgumentList().isEmpty()
                && type.getTypeArgumentList().stream().allMatch(argument ->
                        variables.containsKey(argument.getDeclaration()) || logicalCases && argument.isNothing()),
                site, "checked allocated generic interface application");
        return target;
    }

    private void emitFormal(Owner owner, Tree.MethodDeclaration syntax,
                            Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables, StringBuilder text) {
        var model = syntax.getDeclarationModel();
        require(model.getContainer() == owner.model() && model.isShared() && model.isFormal()
                && model.getTypeParameters().isEmpty() && model.getParameterLists().size() == 1
                && syntax.getSpecifierExpression() == null && SourceLibrarySymbols.name(model.getName(), false),
                syntax, "shared non-generic formal member without a body");
        var parameters = model.getFirstParameterList().getParameters();
        var javaName = model.getName();
        if (model.isDeclaredVoid() && parameters.size() == 1 && javaName.startsWith("set") && javaName.length() > 3
                && Character.isUpperCase(javaName.codePointAt(3))) javaName = "$" + javaName;
        var result = carrier(syntax, model.getType(), variables);
        require(!model.isDeclaredVoid() || model.getType().isAnything(), syntax, "logical Anything for declared void");
        if (!javaName.equals(model.getName()))
            text.append("    @").append(METADATA).append("Name(").append(JavaEmitter.quote(model.getName())).append(")\n");
        text.append("    ").append(typeInfo(result, model.isDeclaredVoid())).append('\n')
                .append("    ").append(result.javaName()).append(' ').append(javaName).append('(');
        var types = new ArrayList<SourceLibrarySymbols.TypeUse>();
        var inputs = new ArrayList<String>();
        for (var parameter : parameters) {
            require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getDeclaration() == model
                    && SourceLibrarySymbols.name(parameter.getName(), false), syntax, "required checked formal parameter");
            var type = carrier(syntax, parameter.getType(), variables);
            types.add(type);
            inputs.add(typeInfo(type, false) + " @" + METADATA + "Name(" + JavaEmitter.quote(parameter.getName()) + ") "
                    + type.javaName() + " " + parameter.getName());
        }
        text.append(String.join(", ", inputs)).append(");\n");
        var descriptor = types.stream().map(CheckedEmissionRuntimeProduct::descriptor).collect(Collectors.joining("", "(", ")"))
                + descriptor(result);
        var slot = slot(owner, model, javaName, descriptor);
        genericBranch(owner, syntax, slot, "formal", types.stream().map(SourceLibrarySymbols.TypeUse::logical)
                .collect(Collectors.joining(",", "(", ")->")) + result.logical(), "Checked abstract interface method");
    }

    private static SourceLibrarySymbols.TypeUse carrier(Node site, Type type,
                                                        Map<TypeParameter, SourceLibrarySymbols.TypeVariable> variables) {
        var variable = variables.get(type.getDeclaration());
        var logical = logical(type);
        if (variable != null) return new SourceLibrarySymbols.TypeUse(variable.name(), OBJECT, logical, Set.of(OBJECT));
        if (type.isAnything() || type.isObject()) return new SourceLibrarySymbols.TypeUse(OBJECT, OBJECT, logical, Set.of(OBJECT));
        if (type.getDeclaration() == site.getUnit().getIntegerDeclaration())
            return new SourceLibrarySymbols.TypeUse("long", "long", logical, Set.of());
        throw failure(site, "unresolved checked carrier " + logical);
    }

    private static String descriptor(SourceLibrarySymbols.TypeUse type) {
        return switch (type.erasure()) {
            case "long" -> "J";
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
        genericRow(kind, owner.unit().unit().sourceName(), site.getToken().getLine(), site.getToken().getCharPositionInLine() + 1,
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
        genericLedger.append(kind).append('\t').append(source).append('\t').append(line).append('\t').append(column)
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
