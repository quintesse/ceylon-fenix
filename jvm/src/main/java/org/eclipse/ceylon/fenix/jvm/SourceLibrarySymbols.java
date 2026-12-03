package org.eclipse.ceylon.fenix.jvm;

import java.lang.module.ModuleFinder;
import java.lang.reflect.Modifier;
import java.util.*;
import javax.lang.model.SourceVersion;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Checked declarations and their library linkage, independent of application bindings. */
final class SourceLibrarySymbols {
    enum Shape { CLASS, INTERFACE, OBJECT, VALUE }
    record TypeUse(String javaName, String erasure, String logical, Set<String> references) {
        TypeUse { references = Set.copyOf(references); }
    }
    record TypeVariable(String owner, int position, String name, String variance) {}
    record ConstructorParameter(String name, TypeUse type) {}
    record Member(String owner, String javaName, boolean shared, String sourceName,
                  TypeUse result, List<TypeUse> parameters, String rootOwner, String rootName, boolean callable,
                  List<TypeUse> bodyParameters, List<String> typeParameters) {
        Member(String owner, String javaName, boolean shared, String sourceName, TypeUse result,
                List<TypeUse> parameters, String rootOwner, String rootName, boolean callable) {
            this(owner, javaName, shared, sourceName, result, parameters, rootOwner, rootName, callable, parameters, List.of());
        }

        Member(String owner, String javaName, boolean shared, String sourceName, TypeUse result,
                List<TypeUse> parameters, String rootOwner, String rootName, boolean callable,
                List<TypeUse> bodyParameters) {
            this(owner, javaName, shared, sourceName, result, parameters, rootOwner, rootName, callable, bodyParameters, List.of());
        }

        Member {
            typeParameters = List.copyOf(typeParameters);
            parameters = List.copyOf(parameters);
            bodyParameters = List.copyOf(bodyParameters);
        }
    }
    record Owner(String packageName, String name, Shape shape, boolean shared, String sourceName, Node syntax) {
        String binaryName() { return packageName + "." + name; }
    }
    record DeclarationShape(String packageName, String name, Shape shape, boolean shared, String sourceName,
                            List<TypeVariable> variables, List<TypeUse> parents,
                            List<ConstructorParameter> constructor, TypeUse valueType, List<TypeUse> physicalParents) {
        DeclarationShape(String packageName, String name, Shape shape, boolean shared, String sourceName,
                List<TypeVariable> variables, List<TypeUse> parents, List<ConstructorParameter> constructor, TypeUse valueType) {
            this(packageName, name, shape, shared, sourceName, variables, parents, constructor, valueType, parents);
        }

        String binaryName() { return packageName + "." + name; }
    }
    record Linkage(Map<ScalarIr.Reference, DeclarationShape> objects, Map<String, DeclarationShape> values,
                   Map<String, Member> implementations, Map<String, String> slots) {}

    private static final Set<String> CONTEXTUAL = Set.of("exports", "module", "open", "opens", "permits",
            "provides", "record", "requires", "sealed", "to", "transitive", "uses", "var", "when", "with", "yield");
    private static final Set<String> SYSTEM_PACKAGES = ModuleFinder.ofSystem().findAll().stream()
            .flatMap(module -> module.descriptor().packages().stream())
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
    private static final Set<String> RESERVED_PREFIXES = Set.of("java", "ceylon.language",
            "org.eclipse.ceylon.fenix", "org.eclipse.ceylon.compiler", "org.eclipse.ceylon.model",
            "org.eclipse.ceylon.common");
    private static final Set<String> OBJECT_METHODS = Arrays.stream(Object.class.getDeclaredMethods())
            .filter(method -> !Modifier.isPrivate(method.getModifiers()))
            .map(method -> signature(method.getName(), Arrays.stream(method.getParameterTypes()).map(java.lang.Class::getName).toList()))
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
    private static final TypeUse STRING = new TypeUse("java.lang.String", "java.lang.String", "String", Set.of("java.lang.String"));
    private static final TypeUse NULLABLE_STRING = new TypeUse("java.lang.String", "java.lang.String", "String?", Set.of("java.lang.String"));
    private static final TypeUse VOID = new TypeUse("void", "void", "void", Set.of());
    private static final TypeUse FLOAT = new TypeUse("double", "double", "Float", Set.of());
    private static final TypeUse INTEGER = new TypeUse("long", "long", "Integer", Set.of());
    private static final TypeUse BOOLEAN = new TypeUse("boolean", "boolean", "Boolean", Set.of());

    private static final class Rejected extends RuntimeException {
        Rejected() { super(null, null, false, false); }
    }

    private final List<Diagnostic> diagnostics;
    private final PublishedProtocols protocols;
    private final Map<Declaration, Owner> owners = new IdentityHashMap<>();
    private final Map<Declaration, DeclarationShape> declarations = new IdentityHashMap<>();
    private final Map<Declaration, Member> members = new IdentityHashMap<>();
    private final Map<Declaration, Tree.Declaration> memberSites = new IdentityHashMap<>();
    private final Set<Declaration> parameters = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<String> binaryNames = new HashSet<>();
    private final Set<String> sourcePaths = new HashSet<>();
    private final Map<String, String> packagePaths = new HashMap<>();
    private final boolean windows = System.getProperty("os.name").startsWith("Windows");
    private String source;

    private SourceLibrarySymbols(PublishedProtocols protocols, List<Diagnostic> diagnostics) {
        this.protocols = protocols;
        this.diagnostics = diagnostics;
    }

    static SourceLibrarySymbols inspect(TypecheckResult checked, PublishedProtocols protocols, List<Diagnostic> diagnostics) {
        var symbols = new SourceLibrarySymbols(protocols, diagnostics);
        for (var unit : checked.units()) {
            symbols.source = unit.sourceName();
            var syntax = unit.compilationUnit();
            var site = syntax.getDeclarations().isEmpty() ? syntax : syntax.getDeclarations().getFirst();
            symbols.packageName(unit.packageName(), site);
            if (symbols.windows)
                symbols.windowsPaths(unit.packageName(), syntax.getUnit().getFilename(), site);
            for (var declaration : unit.compilationUnit().getDeclarations()) {
                try {
                    symbols.inventory(unit.packageName(), declaration);
                }
                catch (Rejected ignored) { /* Check other declarations in the batch. */ }
            }
        }
        for (var unit : checked.units()) {
            symbols.source = unit.sourceName();
            if (unit.compilationUnit().getImportList() != null)
                for (var imported : unit.compilationUnit().getImportList().getImports())
                    symbols.imported(imported, checked);
            for (var declaration : unit.compilationUnit().getDeclarations()) {
                try { symbols.shape(declaration); }
                catch (Rejected ignored) { /* Check other declarations in the batch. */ }
            }
        }
        if (diagnostics.stream().noneMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) {
            for (var entry : symbols.owners.entrySet()) {
                if (!(entry.getKey() instanceof ClassOrInterface model)) continue;
                symbols.source = entry.getValue().sourceName();
                try { symbols.signatures(model, entry.getValue()); }
                catch (Rejected ignored) { /* Check other owners in the batch. */ }
            }
            for (var unit : checked.units()) {
                symbols.source = unit.sourceName();
                for (var declaration : unit.compilationUnit().getDeclarations()) {
                    try { symbols.body(declaration); }
                    catch (Rejected ignored) { /* Check other declarations in the batch. */ }
                }
            }
        }
        return symbols;
    }

    private void imported(Tree.Import imported, TypecheckResult checked) {
        var name = imported.getImportPath().getModel().getNameAsString();
        if (checked.units().stream().anyMatch(candidate -> candidate.packageName().equals(name))) return;
        var members = imported.getImportMemberOrTypeList();
        if (name.equals("ceylon.language") && members.getImportWildcard() == null
                && members.getImportMemberOrTypes().stream().allMatch(member -> member.getImportMemberOrTypeList() == null
                    && (protocols.owner(member.getDeclarationModel()) != null
                        || protocols.singleton(member.getDeclarationModel()) != null
                        || protocols.unaryCallable() && member.getDeclarationModel() == member.getUnit().getCallableDeclaration()
                        || Set.of("String", "null", "print", "shared", "formal", "default", "actual")
                            .contains(member.getDeclarationModel().getName())))) return;
        diagnose(imported, "Source libraries support imports from the supplied source packages and admitted language declarations");
    }

    private void packageName(String pkg, Node site) {
        if (pkg.isEmpty() || Arrays.stream(pkg.split("\\.")).anyMatch(part -> !name(part, false))
                || SYSTEM_PACKAGES.contains(pkg)
                || RESERVED_PREFIXES.stream().anyMatch(prefix -> pkg.equals(prefix) || pkg.startsWith(prefix + ".")))
            diagnose(site, "Source libraries require an admitted named package: " + pkg);
    }
    private void windowsPaths(String pkg, String file, Node site) {
        if (!sourcePaths.add((pkg + "/" + file).toLowerCase(Locale.ROOT)))
            diagnose(site, "Library source paths collide on Windows");
        for (var parent = pkg; !parent.isEmpty(); ) {
            var previous = packagePaths.putIfAbsent(parent.toLowerCase(Locale.ROOT), parent);
            if (previous != null && !previous.equals(parent))
                diagnose(site, "Library package paths collide on Windows: " + previous + " and " + parent);
            int dot = parent.lastIndexOf('.');
            parent = dot < 0 ? "" : parent.substring(0, dot);
        }
    }
    private void inventory(String pkg, Tree.Declaration syntax) {
        Shape shape;
        if (syntax instanceof Tree.InterfaceDefinition) shape = Shape.INTERFACE;
        else if (syntax instanceof Tree.ClassDefinition) shape = Shape.CLASS;
        else if (syntax instanceof Tree.ObjectDefinition) shape = Shape.OBJECT;
        else if (syntax instanceof Tree.AttributeDeclaration) shape = Shape.VALUE;
        else { reject(syntax, "Unsupported source-library declaration"); return; }
        boolean type = shape == Shape.CLASS || shape == Shape.INTERFACE;
        registerOwner(owners, syntax, allocateOwner(pkg, syntax, type, shape));
    }

    private Owner allocateOwner(String pkg, Tree.Declaration syntax, boolean type, Shape shape) {
        var model = syntax.getDeclarationModel();
        requireName(model.getName(), type, syntax);
        var owner = new Owner(pkg, ownerName(model.getName(), type), shape, model.isShared(), source, syntax);
        var nameKey = ownerKey(owner.binaryName(), windows);
        if (!binaryNames.add(nameKey)) reject(syntax, "Generated library owner collides: " + owner.binaryName());
        return owner;
    }

    static String ownerName(String name, boolean type) { return type ? name : name + "_"; }

    static String ownerKey(String binaryName, boolean windows) {
        return windows ? binaryName.toLowerCase(Locale.ROOT) : binaryName;
    }

    static <T> void registerOwner(Map<Declaration, T> owners, Tree.Declaration syntax, T owner) {
        owners.put(syntax.getDeclarationModel(), owner);
        if (syntax instanceof Tree.ObjectDefinition object) owners.put(object.getAnonymousClass(), owner);
    }

    private void shape(Tree.Declaration syntax) {
        var owner = owners.get(syntax.getDeclarationModel());
        if (owner == null) return;
        List<TypeVariable> variables = List.of();
        List<TypeUse> parents = List.of();
        List<ConstructorParameter> constructor = List.of();
        TypeUse valueType = null;
        Declaration ownerModel = syntax.getDeclarationModel();
        if (syntax instanceof Tree.InterfaceDefinition iface) {
            var model = iface.getDeclarationModel();
            if (iface.getSatisfiedTypes() != null || iface.getCaseTypes() != null
                    || iface.getTypeConstraintList() != null || iface.getDynamic())
                reject(syntax, "Source library interfaces require a plain interface with implicitly bounded type parameters");
            var declared = new ArrayList<TypeVariable>();
            for (var parameter : model.getTypeParameters()) {
                requireName(parameter.getName(), true, iface);
                if (parameter.isConstrained() || parameter.isDefaulted() || parameter.isTypeConstructor())
                    reject(iface, "Source library type parameters must be implicitly bounded references");
                declared.add(new TypeVariable(owner.binaryName(), declared.size(), parameter.getName(),
                        parameter.isContravariant() ? "in" : parameter.isCovariant() ? "out" : "invariant"));
            }
            variables = List.copyOf(declared);
            memberShapes(iface.getInterfaceBody(), owner, model);
        } else if (syntax instanceof Tree.ClassDefinition klass) {
            var model = klass.getDeclarationModel();
            if (model.isAbstract() || !model.getTypeParameters().isEmpty() || klass.getCaseTypes() != null
                    || klass.getExtendedType() != null
                    || klass.getParameterList() == null
                    || model.getSatisfiedTypes().size() > 1)
                reject(klass, "Source library classes require a concrete nongeneric positional initializer and at most one source interface");
            var appliedParents = new ArrayList<TypeUse>();
            for (var edge : model.getSatisfiedTypes()) {
                var parent = edge.resolveAliases();
                if (!(parent.getDeclaration() instanceof Interface protocol) || parent.involvesTypeParameters())
                    reject(klass, "Source library class satisfaction requires one closed source interface");
                if (((ClassOrInterface) parent.getDeclaration()).getSelfType() != null
                        && protocols.owner(parent.getDeclaration()) != null
                        && !parent.getTypeArgumentList().getFirst().isExactly(model.getType()))
                    reject(klass, "Published source library protocol requires the exact source-library self type: " + parent.asString());
                appliedParents.add(type(parent, owner, model, owner.shared(), klass));
            }
            parents = List.copyOf(appliedParents);
            var inputs = new ArrayList<ConstructorParameter>();
            for (var parameter : klass.getParameterList().getParameters()) {
                if (!(parameter instanceof Tree.ValueParameterDeclaration))
                    reject(parameter, "Source library constructors require inline required immutable parameters");
                var typed = ((Tree.ValueParameterDeclaration)parameter).getTypedDeclaration();
                var checked = parameter.getParameterModel();
                if (checked.isDefaulted() || checked.isSequenced() || !(checked.getModel() instanceof Value value)
                        || value.isVariable())
                    reject(parameter, "Source library constructors require inline required immutable parameters");
                var value = (Value)checked.getModel();
                requireName(value.getName(), false, parameter);
                inputs.add(new ConstructorParameter(value.getName(), type(value.getType(), owner, model, owner.shared(), parameter)));
                parameters.add(value);
                if (value.isShared()) member(value, typed, owner, model, List.of(), value.getType());
            }
            constructor = List.copyOf(inputs);
            memberShapes(klass.getClassBody(), owner, model);
        } else if (syntax instanceof Tree.ObjectDefinition object) {
            var model = object.getAnonymousClass();
            if (object.getExtendedType() != null || object.getSatisfiedTypes() != null
                    || model.getExtendedType().getDeclaration() != syntax.getUnit().getBasicDeclaration())
                reject(object, "Source library objects require an implicit Basic superclass and no interfaces");
            ownerModel = model;
            memberShapes(object.getClassBody(), owner, model);
        } else if (syntax instanceof Tree.AttributeDeclaration attribute) {
            var value = attribute.getDeclarationModel();
            var initializer = attribute.getSpecifierOrInitializerExpression();
            if (value.isVariable() || value.isLate() || value.getSetter() != null
                    || initializer == null || initializer instanceof Tree.LazySpecifierExpression)
                reject(attribute, "Source libraries require stored immutable top-level values");
            valueType = type(value.getType(), owner, null, owner.shared(), attribute);
        }
        declarations.put(ownerModel, new DeclarationShape(owner.packageName(), owner.name(), owner.shape(),
                owner.shared(), owner.sourceName(), variables, parents, constructor, valueType));
    }

    private void memberShapes(Tree.Body body, Owner owner, ClassOrInterface model) {
        for (var statement : body.getStatements()) {
            if (statement instanceof Tree.AnyMethod method) {
                var declaration = method.getDeclarationModel();
                if (!declaration.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                        || declaration.isFormal() && !declaration.isShared())
                    reject(method, "Source library methods require one positional list without method type parameters");
                var inputs = new ArrayList<TypeUse>();
                boolean exported = owner.shared() && declaration.isShared();
                for (var parameter : method.getParameterLists().getFirst().getParameters()) {
                    var checked = parameter.getParameterModel();
                    boolean inherited = declaration.isActual() && protocols.slot(root(declaration)) != null
                            && parameter instanceof Tree.ValueParameterDeclaration value
                            && value.getTypedDeclaration() instanceof Tree.AttributeDeclaration attribute
                            && attribute.getSpecifierOrInitializerExpression() == null;
                    var reference = parameter instanceof Tree.ValueParameterDeclaration && checked.getModel() instanceof Value;
                    var callable = parameter instanceof Tree.FunctionalParameterDeclaration && checked.getModel() instanceof Function
                            && protocols.unaryCallable();
                    if (checked.isDefaulted() && !inherited || checked.isSequenced() || !(reference || callable))
                        reject(parameter, "Source library methods require inline required reference parameters");
                    requireName(checked.getName(), false, parameter);
                    var checkedType = callable
                            ? declaration.getTypedReference().getTypedParameter(checked).getFullType() : checked.getType();
                    inputs.add(type(checkedType, owner, model, exported, parameter));
                    parameters.add(checked.getModel());
                }
                member(declaration, method, owner, model, inputs, declaration.isDeclaredVoid() ? null : declaration.getType());
            } else if (statement instanceof Tree.AttributeDeclaration attribute) {
                var value = attribute.getDeclarationModel();
                if (value.isVariable() && (value.isShared() || model instanceof Interface)
                        || value.isLate() || value.getSetter() != null
                        || !value.isFormal() && attribute.getSpecifierOrInitializerExpression() == null)
                    reject(attribute, "Source library state and getters require immutable declarations");
                member(value, attribute, owner, model, List.of(), value.getType());
            } else if (statement instanceof Tree.Declaration) {
                reject(statement, "Unsupported source-library member declaration");
            }
        }
    }

    static String getter(String name) {
        return "get" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    static TypeUse scalarGetter(ScalarIr.Kind kind) {
        if (kind == ScalarIr.Kind.INTEGER) return INTEGER;
        if (kind == ScalarIr.Kind.STRING) return STRING;
        if (kind == ScalarIr.Kind.FLOAT) return FLOAT;
        if (kind == ScalarIr.Kind.BOOLEAN) return BOOLEAN;
        throw new IllegalStateException("Unsupported scalar library getter " + kind);
    }

    private void member(Declaration declaration, Tree.Declaration syntax, Owner owner, ClassOrInterface model,
            List<TypeUse> inputs, Type type) {
        requireName(declaration.getName(), false, syntax);
        var result = type == null ? VOID : type(type, owner, model, owner.shared() && declaration.isShared(), syntax);
        var root = root(declaration);
        var rootDeclaration = owners.get(root.getContainer());
        var published = protocols.slot(root);
        if (rootDeclaration == null && published == null)
            reject(syntax, "Source library refinement requires a supplied source declaration");
        if (published != null && published.owner().equals(LanguageRuntime.ITERATOR) && published.name().equals("next")
                && (result == STRING || result == NULLABLE_STRING))
            result = new TypeUse("java.lang.Object", "java.lang.Object", result.logical(), Set.of("java.lang.Object"));
        var name = declaration.getName();
        var javaName = declaration instanceof Value ? getter(name) : name;
        boolean callable = declaration.isShared() || !(syntax instanceof Tree.AttributeDeclaration attribute)
                || attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression;
        members.put(declaration, new Member(owner.binaryName(), javaName, declaration.isShared(),
                name, result, inputs, rootDeclaration == null ? published.owner() : rootDeclaration.binaryName(),
                root.getName(), callable));
        memberSites.put(declaration, syntax);
    }

    private TypeUse type(Type input, Owner owner, ClassOrInterface model, boolean exported, Node site) {
        var type = input.resolveAliases();
        var declaration = type.getDeclaration();
        var unit = site.getUnit();
        if (type.isExactly(unit.getStringType())) return STRING;
        if (type.isExactly(unit.getOptionalType(unit.getStringType()))) return NULLABLE_STRING;
        if (type.isExactly(unit.getIntegerType())) return INTEGER;
        if (type.isExactly(unit.getObjectType()) || type.isExactly(unit.getAnythingType()))
            return CheckedLibraryExports.type(type);
        if (type.isExactly(unit.getBooleanType())) return BOOLEAN;
        if (declaration == unit.getCallableDeclaration()) {
            var formals = unit.getCallableArgumentTypes(type);
            if (!protocols.unaryCallable() || formals.size() != 1
                    || !unit.getCallableTuple(type).isExactly(unit.getTupleType(formals, null, -1)))
                reject(site, "Source library Callable requires an authenticated fixed unary reference signature");
            var inputType = type(formals.getFirst(), owner, model, exported, site);
            var logicalResult = unit.getCallableReturnType(type);
            var carrier = type(logicalResult, owner, model, exported, site);
            var box = carrier == STRING || carrier == NULLABLE_STRING ? LanguageRuntime.STRING
                    : carrier == BOOLEAN && protocols.nativeBooleanBox() ? LanguageRuntime.BOOLEAN : null;
            var result = box == null ? carrier : new TypeUse(box, box, carrier.logical(), Set.of(box));
            if (inputType.references().isEmpty() || result.references().isEmpty())
                reject(site, "Source library Callable requires an authenticated fixed unary reference signature");
            return new TypeUse(applied(LanguageRuntime.CALLABLE, List.of(result.javaName())), LanguageRuntime.CALLABLE,
                    type.asString(), Set.copyOf(List.of(LanguageRuntime.CALLABLE, result.erasure())));
        }
        if (type.isUnion()) {
            var finished = unit.getLanguageModuleDeclaration("Finished");
            if (protocols.owner(finished) != null && type.getCaseTypes().stream().anyMatch(part -> part.getDeclaration() == finished)
                    && type.getCaseTypes().stream().allMatch(part -> part.getDeclaration() == finished
                        || part.isSubtypeOf(unit.getNullType()) || part.isExactly(unit.getStringType())
                        || owners.containsKey(part.getDeclaration())))
                return new TypeUse("java.lang.Object", "java.lang.Object", type.asString(), Set.of("java.lang.Object"));
        }
        if (declaration instanceof TypeParameter parameter && parameter.getContainer() == model
                && model instanceof Interface)
            return new TypeUse(parameter.getName(), "java.lang.Object",
                    owners.get(model).binaryName() + "#" + model.getTypeParameters().indexOf(parameter), Set.of());
        var target = owners.get(declaration);
        var published = protocols.owner(declaration);
        if (published != null) {
            var actuals = type.getTypeArgumentList();
            if (declaration instanceof ClassOrInterface protocol && protocol.getSelfType() == null) {
                if (!type.getVarianceOverrides().isEmpty()) reject(site, "Source library protocol arguments require checked unprojected types");
                var arguments = new ArrayList<TypeUse>();
                var references = new TreeSet<String>();
                references.add(published);
                for (var actual : actuals) {
                    boolean absent = actual.isNothing() || actual.isExactly(unit.getNullType());
                    var argument = absent && published.equals(LanguageRuntime.ITERABLE)
                            ? new TypeUse("java.lang.Object", "java.lang.Object", actual.asString(), Set.of("java.lang.Object"))
                            : absent ? CheckedLibraryExports.type(actual) : type(actual, owner, model, exported, site);
                    if (argument.references().isEmpty() && !(actual.getDeclaration() instanceof TypeParameter))
                        reject(site, "Source library protocol arguments require an admitted reference carrier");
                    if ((argument == STRING || argument == NULLABLE_STRING)
                            && (published.equals(LanguageRuntime.ITERATOR) || published.equals(LanguageRuntime.ITERABLE)
                                || published.equals(LanguageRuntime.LIST)
                                || published.equals(LanguageRuntime.SEQUENTIAL) || published.equals(LanguageRuntime.SEQUENCE))) {
                        var text = LanguageRuntime.STRING;
                        argument = new TypeUse(text, text, argument.logical(), Set.of(text));
                    }
                    arguments.add(argument);
                    references.addAll(argument.references());
                }
                return new TypeUse(applied(published, arguments.stream().map(TypeUse::javaName).toList()), published,
                        applied(published, arguments.stream().map(TypeUse::logical).toList()), references);
            }
            if (!type.getVarianceOverrides().isEmpty() || actuals.size() != 1
                    || !(actuals.getFirst().getDeclaration() instanceof ClassOrInterface)
                    || !owners.containsKey(actuals.getFirst().getDeclaration()))
                reject(site, "Source library protocol applications require the exact source-library self type: " + type.asString());
            var self = actuals.getFirst();
            var view = self.getSupertype(declaration);
            if (view == null || !view.isExactly(type))
                reject(site, "Source library protocol applications require the exact source-library self type: " + type.asString());
            var argument = type(self, owner, model, exported, site);
            return new TypeUse(applied(published, List.of(argument.javaName())), published,
                    applied(published, List.of(argument.logical())), Set.of(published, argument.erasure()));
        }
        if (target == null || target.shape() == Shape.VALUE || !type.getVarianceOverrides().isEmpty())
            reject(site, "Source library types require admitted source references, String or String?");
        if (!target.shared() && (exported || !owner.packageName().equals(target.packageName())))
            reject(site, "Source library signature references an inaccessible type: " + target.binaryName());
        var arguments = type.getTypeArgumentList().stream().map(argument -> type(argument, owner, model, exported, site)).toList();
        var references = new TreeSet<String>();
        references.add(target.binaryName());
        arguments.forEach(argument -> references.addAll(argument.references()));
        return new TypeUse(applied(target.binaryName(), arguments.stream().map(TypeUse::javaName).toList()),
                target.binaryName(), applied(target.binaryName(), arguments.stream().map(TypeUse::logical).toList()), references);
    }

    private void signatures(ClassOrInterface model, Owner owner) {
        if (owner.shape() == Shape.CLASS && !protocols.implementsArchiveContracts(model, members::containsKey))
            reject(owner.syntax(), "Concrete source library class requires implementations of the selected runtime's abstract slots");
        var occupied = new HashMap<String, Declaration>();
        for (var parent : model.getSatisfiedTypes())
            for (var inherited : parent.getDeclaration().getMembers()) {
                var member = memberShape(inherited);
                if (member == null || !member.shared()) continue;
                signature(occupied, erased(member), inherited, owner.syntax());
                if (inherited instanceof Function method && method.getTypeParameters().isEmpty()) {
                    var reference = parent.getTypedReference(method, List.of());
                    var parameters = method.getFirstParameterList().getParameters().stream()
                            .map(parameter -> type(reference.getTypedParameter(parameter).getFullType(),
                                    owner, model, owner.shared(), owner.syntax()).erasure()).toList();
                    signature(occupied, signature(member.javaName(), parameters), inherited, owner.syntax());
                }
            }
        for (var actual : model.getMembers()) {
            var member = members.get(actual);
            if (member == null || !member.callable()) continue;
            var syntax = memberSites.get(actual);
            signature(occupied, erased(member), actual, syntax);
            var root = root(actual);
            if (root != actual) {
                signature(occupied, erased(memberShape(root)), actual, syntax);
                var inherited = model.getType().getTypedReference((TypedDeclaration)root, List.of()).getType();
                requireJavaApplication(((TypedDeclaration)actual).getType(), inherited, syntax,
                        "Source library refinement requires a Java-compatible applied result");
            }
        }
    }

    private Member memberShape(Declaration declaration) {
        var sourceMember = members.get(declaration);
        if (sourceMember != null) return sourceMember;
        var exported = protocols.slot(declaration);
        if (exported == null) return null;
        var parameters = declaration instanceof Function method
                ? method.getFirstParameterList().getParameters().stream()
                    .map(parameter -> CheckedLibraryExports.type(CheckedLibraryExports.formalType(parameter))).toList()
                : List.<TypeUse>of();
        return new Member(exported.owner(), exported.name(), true, declaration.getName(),
                CheckedLibraryExports.type(((TypedDeclaration)declaration).getType()), parameters,
                exported.owner(), exported.name(), true);
    }

    private void requireJavaApplication(Type source, Type expected, Node site, String message) {
        var target = expected.resolveAliases();
        if (target.getTypeArgumentList().isEmpty()
                || !owners.containsKey(target.getDeclaration()) && protocols.owner(target.getDeclaration()) == null) return;
        var view = source.resolveAliases().getSupertype(target.getDeclaration());
        if (view == null || !sameJavaType(view, target)
                && !(protocols.owner(target.getDeclaration()) != null && bottomCovariance(view, target)))
            reject(site, message + ": " + source.asString() + " cannot be represented as " + expected.asString());
    }

    private static boolean bottomCovariance(Type actual, Type target) {
        return actual.isSubtypeOf(target) && actual.getVarianceOverrides().isEmpty()
                && target.getVarianceOverrides().isEmpty()
                && target.getDeclaration().getTypeParameters().stream().allMatch(parameter -> {
                    var source = actual.getTypeArguments().get(parameter);
                    return source != null && (parameter.isCovariant() && source.isNothing()
                            || sameJavaType(source, target.getTypeArguments().get(parameter)));
                });
    }

    private static boolean sameJavaType(Type left, Type right) {
        left = left.resolveAliases();
        right = right.resolveAliases();
        var unit = left.getDeclaration().getUnit();
        var string = unit.getStringType();
        var nullableString = unit.getOptionalType(string);
        if ((left.isExactly(string) || left.isExactly(nullableString))
                && (right.isExactly(string) || right.isExactly(nullableString))) return true;
        if (left.getDeclaration() != right.getDeclaration()
                || !left.getVarianceOverrides().isEmpty() || !right.getVarianceOverrides().isEmpty()) return false;
        var from = left.getTypeArgumentList();
        var to = right.getTypeArgumentList();
        if (from.size() != to.size()) return false;
        for (int i = 0; i < from.size(); i++)
            if (!sameJavaType(from.get(i), to.get(i))) return false;
        return true;
    }

    private static String erased(Member member) {
        return signature(member.javaName(), member.parameters().stream().map(TypeUse::erasure).toList());
    }
    private void signature(Map<String, Declaration> occupied, String signature, Declaration actual, Node site) {
        var root = root(actual);
        var previous = occupied.putIfAbsent(signature, root);
        if (OBJECT_METHODS.contains(signature) || previous != null && previous != root)
            diagnose(site, "Generated library signature collision: " + signature);
    }

    private void body(Tree.Declaration syntax) {
        if (syntax instanceof Tree.ClassDefinition klass) statements(klass.getClassBody(), null);
        else if (syntax instanceof Tree.InterfaceDefinition iface) statements(iface.getInterfaceBody(), null);
        else if (syntax instanceof Tree.ObjectDefinition object) statements(object.getClassBody(), null);
        else if (syntax instanceof Tree.AttributeDeclaration attribute)
            typedExpression(attribute.getSpecifierOrInitializerExpression().getExpression(), attribute.getDeclarationModel().getType());
    }

    private void statements(Tree.Body body, Type returnType) {
        for (var statement : body.getStatements()) {
            if (statement instanceof Tree.Declaration && returnType != null)
                reject(statement, "Source library bodies do not support local declarations");
            switch (statement) {
                case Tree.MethodDefinition method -> statements(method.getBlock(), method.getDeclarationModel().getType());
                case Tree.MethodDeclaration method -> {
                    if (method.getSpecifierExpression() != null)
                        typedExpression(method.getSpecifierExpression().getExpression(), method.getDeclarationModel().getType());
                }
                case Tree.AttributeDeclaration attribute -> {
                    var initializer = attribute.getSpecifierOrInitializerExpression();
                    if (initializer != null)
                        typedExpression(initializer.getExpression(), attribute.getDeclarationModel().getType());
                }
                case Tree.ExpressionStatement effect -> expression(effect.getExpression());
                case Tree.SpecifierStatement assignment when !assignment.getRefinement()
                        && assignment.getBaseMemberExpression() instanceof Tree.BaseMemberExpression member
                        && member.getDeclaration() instanceof Value value && value.isVariable()
                        && members.containsKey(value) && !value.isShared() ->
                        typedExpression(assignment.getSpecifierExpression().getExpression(), value.getType());
                case Tree.IfStatement conditional -> {
                    for (var condition : conditional.getIfClause().getConditionList().getConditions()) {
                        if (condition instanceof Tree.BooleanCondition test) expression(test.getExpression());
                        else if (condition instanceof Tree.IsCondition test
                                && test.getVariable() instanceof Tree.Variable binding
                                && test.getType().getTypeModel().getDeclaration() ==
                                    condition.getUnit().getLanguageModuleDeclaration("Finished")
                                && protocols.owner(test.getType().getTypeModel().getDeclaration()) != null) {
                            expression(binding.getSpecifierExpression().getExpression());
                            parameters.add(binding.getDeclarationModel());
                        } else reject(condition, "Source library branches require Boolean expressions");
                    }
                    statements(conditional.getIfClause().getBlock(), returnType);
                    if (conditional.getElseClause() != null)
                        statements(conditional.getElseClause().getBlock(), returnType);
                }
                case Tree.Return result -> {
                    if (result.getExpression() != null) typedExpression(result.getExpression(), Objects.requireNonNull(returnType));
                }
                default -> reject(statement, "Unsupported source-library statement");
            }
        }
    }

    private void typedExpression(Tree.Expression expression, Type expected) {
        expression(expression);
        requireJavaApplication(expression.getTypeModel(), expected, expression,
                "Source library expression requires a Java-compatible applied type");
    }
    private void expression(Tree.Term term) {
        switch (term) {
            case Tree.Expression expression -> expression(expression.getTerm());
            case Tree.StringLiteral ignored -> {}
            case Tree.NaturalLiteral ignored -> {}
            case Tree.This ignored -> {}
            case Tree.FunctionArgument lambda -> {
                if (!protocols.unaryCallable() || lambda.getParameterLists().size() != 1
                        || lambda.getParameterLists().getFirst().getParameters().size() != 1
                        || !(lambda.getParameterLists().getFirst().getParameters().getFirst() instanceof Tree.ValueParameterDeclaration)
                        || lambda.getExpression() == null)
                    reject(lambda, "Source library closures require an authenticated fixed unary expression body");
                var parameter = lambda.getParameterLists().getFirst().getParameters().getFirst().getParameterModel();
                parameters.add(parameter.getModel());
                typedExpression(lambda.getExpression(), lambda.getUnit().getCallableReturnType(lambda.getTypeModel()));
            }
            case Tree.AssignOp assignment when assignment.getLeftTerm() instanceof Tree.BaseMemberExpression member
                    && member.getDeclaration() instanceof Value value && value.isVariable()
                    && members.containsKey(value) && !value.isShared() -> {
                expression(assignment.getRightTerm());
                requireJavaApplication(assignment.getRightTerm().getTypeModel(), value.getType(), assignment,
                        "Source library assignment requires a Java-compatible applied type");
            }
            case Tree.BinaryOperatorExpression binary -> {
                expression(binary.getLeftTerm());
                expression(binary.getRightTerm());
            }
            case Tree.UnaryOperatorExpression unary -> expression(unary.getTerm());
            case Tree.BaseMemberExpression member -> {
                var declaration = member.getDeclaration();
                if (declaration instanceof Function)
                    reject(term, "Source library methods require direct calls");
                if (!members.containsKey(declaration) && !parameters.contains(declaration) && !owners.containsKey(declaration)
                        && protocols.slot(declaration) == null
                        && protocols.singleton(declaration) == null
                        && declaration != term.getUnit().getNullValueDeclaration()
                        && declaration != term.getUnit().getTrueValueDeclaration()
                        && declaration != term.getUnit().getFalseValueDeclaration())
                    reject(term, "Unsupported source-library reference");
            }
            case Tree.QualifiedMemberExpression member -> {
                if (member.getDeclaration() instanceof Function)
                    reject(term, "Source library methods require direct calls");
                if (memberShape(member.getDeclaration()) == null)
                    reject(term, "Unsupported source-library member access");
                expression(member.getPrimary());
            }
            case Tree.IndexExpression index when protocols.index(index) != null -> {
                expression(index.getPrimary());
                expression(((Tree.Element) index.getElementOrRange()).getExpression());
            }
            case Tree.InvocationExpression invocation -> invocation(invocation);
            default -> reject(term, "Unsupported source-library expression");
        }
    }

    private void invocation(Tree.InvocationExpression invocation) {
        var primary = invocation.getPrimary();
        if (primary instanceof Tree.BaseMemberExpression member && parameters.contains(member.getDeclaration())
                && member.getTypeModel().getDeclaration() == invocation.getUnit().getCallableDeclaration()
                && protocols.unaryCallable()) {
            var formals = invocation.getUnit().getCallableArgumentTypes(member.getTypeModel());
            if (formals.size() != 1 || invocation.getPositionalArgumentList() == null
                    || invocation.getPositionalArgumentList().getPositionalArguments().size() != 1
                    || !(invocation.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
                reject(invocation, "Source library Callable requires an exact checked unary invocation");
            var operand = (Tree.ListedArgument) invocation.getPositionalArgumentList().getPositionalArguments().getFirst();
            typedExpression(operand.getExpression(), formals.getFirst());
            return;
        }
        if (primary instanceof Tree.BaseTypeExpression constructor) {
            var owner = owners.get(constructor.getDeclaration());
            if (owner == null || owner.shape() != Shape.CLASS)
                reject(constructor, "Source library construction requires a supplied concrete class");
        } else if (primary instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() instanceof Function
                && (memberShape(member.getDeclaration()) != null || parameters.contains(member.getDeclaration())
                    || member.getDeclaration() == invocation.getUnit().getLanguageModuleDeclaration("print"))) {
            // A supplied instance method or an admitted top-level call.
        } else if (primary instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() instanceof Function && memberShape(member.getDeclaration()) != null
                && !member.getStaticMethodReference()) {
            expression(member.getPrimary());
        } else reject(primary, "Source libraries support direct calls to supplied members and print");
        var target = ((Tree.MemberOrTypeExpression) primary).getTarget();
        if (invocation.getNamedArgumentList() != null && primary instanceof Tree.StaticMemberOrTypeExpression member
                && member.getDeclaration() instanceof Function method
                && (protocols.slot(method) != null || protocols.slot(root(method)) != null)) {
            var written = CheckedArguments.written(invocation, method.getFirstParameterList().getParameters());
            if (written == null || target == null)
                reject(invocation, "Published protocol calls require checked specified arguments");
            for (var argument : written.entrySet())
                typedExpression(argument.getValue(), target.getTypedParameter(argument.getKey()).getFullType());
            return;
        }
        if (invocation.getNamedArgumentList() != null || invocation.getPositionalArgumentList() == null)
            reject(invocation, "Source library calls require listed positional arguments");
        for (var argument : invocation.getPositionalArgumentList().getPositionalArguments()) {
            if (!(argument instanceof Tree.ListedArgument) || argument.getParameter() == null || target == null)
                reject(argument, "Source library calls require checked listed positional arguments");
            var supplied = ((Tree.ListedArgument) argument).getExpression();
            expression(supplied);
            requireJavaApplication(supplied.getTypeModel(), target.getTypedParameter(argument.getParameter()).getFullType(),
                    supplied, "Source library argument requires a Java-compatible applied type");
        }
    }

    Linkage link(Map<Declaration, ScalarIr.Reference> references, Map<Declaration, String> bindings) {
        var objects = new LinkedHashMap<ScalarIr.Reference, DeclarationShape>();
        var values = new LinkedHashMap<String, DeclarationShape>();
        declarations.forEach((model, shape) -> {
            if (shape.shape() == Shape.VALUE) values.put(Objects.requireNonNull(bindings.get(model)), shape);
            else objects.put(Objects.requireNonNull(references.get(model)), shape);
        });
        var implementations = new LinkedHashMap<String, Member>();
        var slots = new LinkedHashMap<String, String>();
        members.forEach((model, member) -> {
            var binding = bindings.get(model);
            if (binding != null) implementations.put(binding, member);
            var slot = bindings.get(root(model));
            if (slot != null && member.callable()) slots.put(slot, member.javaName());
        });
        return new Linkage(Map.copyOf(objects), Map.copyOf(values), Map.copyOf(implementations), Map.copyOf(slots));
    }

    private static Declaration root(Declaration declaration) {
        while (declaration.getRefinedDeclaration() != declaration)
            declaration = declaration.getRefinedDeclaration();
        return declaration;
    }
    static String applied(String type, List<String> arguments) {
        return arguments.isEmpty() ? type : type + "<" + String.join(",", arguments) + ">";
    }
    private static String signature(String name, List<String> parameters) { return name + "(" + String.join(",", parameters) + ")"; }
    static boolean name(String name, boolean uppercase) {
        return name != null && name.matches(uppercase ? "[A-Z][A-Za-z0-9]*" : "[a-z][A-Za-z0-9]*")
                && SourceVersion.isName(name, SourceVersion.RELEASE_25) && !CONTEXTUAL.contains(name);
    }
    private void requireName(String name, boolean uppercase, Node site) {
        if (!name(name, uppercase)) reject(site, "Unsupported source-library export name: " + name);
    }
    private void diagnose(Node site, String message) {
        diagnostics.add(ScalarLowering.diagnostic(source, site, Diagnostic.Origin.UNSUPPORTED, message));
    }
    private void reject(Node site, String message) {
        diagnose(site, message);
        throw new Rejected();
    }
}
