package org.eclipse.ceylon.fenix.jvm;

import java.lang.module.ModuleFinder;
import java.lang.reflect.Modifier;
import java.util.*;
import javax.lang.model.SourceVersion;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.compiler.typechecker.tree.CustomTree;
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
                  TypeUse result, List<TypeUse> parameters, String rootOwner, String rootName, boolean callable) {
        Member { parameters = List.copyOf(parameters); }
    }
    record Owner(String packageName, String name, Shape shape, boolean shared, String sourceName, Node syntax) {
        String binaryName() { return packageName + "." + name; }
    }
    record DeclarationShape(String packageName, String name, Shape shape, boolean shared, String sourceName,
                            List<TypeVariable> variables, List<TypeUse> parents,
                            List<ConstructorParameter> constructor, TypeUse valueType) {
        String binaryName() { return packageName + "." + name; }
    }
    record Linkage(Map<ScalarIr.Reference, DeclarationShape> objects, Map<String, DeclarationShape> values,
                   Map<String, Member> implementations, Map<String, String> slots, boolean sharedIteration,
                   Map<ScalarIr.Reference, Boolean> iterableAbsence) {}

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
    private static final TypeUse BYTE = new TypeUse("byte", "byte", "Byte", Set.of());
    private static final TypeUse INTEGER = new TypeUse("long", "long", "Integer", Set.of());
    private static final TypeUse BOOLEAN = new TypeUse("boolean", "boolean", "Boolean", Set.of());
    private static final TypeUse CHARACTER = new TypeUse("int", "int", "Character", Set.of());
    private static final class Rejected extends RuntimeException {
        Rejected() { super(null, null, false, false); }
    }

    private final List<Diagnostic> diagnostics;
    private final LinkedIterator iterator;
    private final boolean sharedIteration;
    private final boolean sharedCharacter;
    private final Set<LinkedSingleton.Numeric> numericSingletons;
    private final boolean sharedEmpty;
    private final boolean sharedTuple;
    private final boolean publicSingleton;
    private final boolean optionalSingleton;
    private final boolean sharedSingleton;
    private final boolean sharedCallable;
    private final boolean singletonMap;
    private final LinkedIterable iterable;
    private final boolean iterableMap;
    private final ReifiedIterableMembers reifiedIterableMembers;
    private final boolean everyPair;
    private final LinkedArraySequenceSlices slices;
    private final boolean floatAggregates;
    private final boolean nativeFloatAggregates;
    private final boolean nativeFloatExtrema;
    private final boolean floatPair;
    private final boolean floatDirect;
    private final boolean completeFloat;
    private final boolean floatParseResult;
    private final boolean floatParse;
    private final boolean stringBuilder;
    private final boolean formatHelpers;
    private final boolean upstream;
    private final boolean floatFormat;
    private final boolean floatIndexed;
    private final boolean floatArray;
    private final LinkedNumericProtocols numericProtocols;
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
    private boolean entryTuple;
    private boolean internalMap;
    private boolean summary;
    private boolean summaryArgument;
    private boolean keyViews;
    private boolean declarationContainers;
    private boolean typeParameterMaps;
    private boolean mapItems;
    private boolean appliedInterface;
    private boolean appliedClass;
    private boolean iterableLoops;
    private boolean iterableEnumerations;
    private boolean iterableCompanion;
    private boolean correspondenceCompanion;
    private boolean searchableList;
    private boolean searchableListRanges;
    private boolean nativeThrowables;
    private boolean predicateStreams;
    private boolean iterableViews;
    private boolean iterableNested;
    private boolean iterableAccumulators;
    private boolean iterableTables;
    private boolean iterableMaterialization;
    private boolean publicRanges;
    private boolean callableSequences;
    private boolean variadicSequences;
    private final LinkedArgumentSequences.Demand argumentSequences = new LinkedArgumentSequences.Demand();
    private final Set<Declaration> groupedSequenceValues = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean nestedCollectingBody;
    private final Set<Declaration> inclusionResults = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private boolean openNominal;
    private boolean iterableLoopArgument;
    private LinkedIterableCardinality.SeparatorBindings splitSeparators;
    private final Set<Declaration> boxedIdentityMethods = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    private SourceLibrarySymbols(List<Diagnostic> diagnostics, LinkedIterator iterator, boolean sharedIteration,
            boolean sharedEmpty, boolean sharedTuple, boolean sharedSingleton, boolean publicSingleton,
            boolean optionalSingleton, boolean sharedCallable, boolean singletonMap, LinkedIterable iterable, ReifiedIterableMembers reifiedIterableMembers,
            boolean everyPair, LinkedArraySequenceSlices slices, LinkedNumericProtocols numericProtocols, boolean floatAggregates, boolean floatPair, boolean floatDirect,
            boolean floatParseResult, boolean floatParse, boolean stringBuilder, boolean formatHelpers, boolean upstream, boolean floatFormat, boolean floatIndexed, boolean floatArray, boolean nativeFloatAggregates, boolean nativeFloatExtrema, boolean completeFloat) {
        this.diagnostics = diagnostics;
        this.iterator = iterator;
        this.sharedIteration = sharedIteration;
        this.sharedCharacter = iterator.elements().stream().anyMatch(element -> element.box().equals(LanguageRuntime.CHARACTER));
        this.numericSingletons = iterator.numeric();
        this.sharedEmpty = sharedEmpty;
        this.sharedTuple = sharedTuple;
        this.publicSingleton = publicSingleton;
        this.optionalSingleton = optionalSingleton;
        this.sharedSingleton = sharedSingleton;
        this.sharedCallable = sharedCallable;
        this.singletonMap = singletonMap;
        this.iterable = iterable;
        this.reifiedIterableMembers = reifiedIterableMembers;
        this.iterableMap = reifiedIterableMembers != null;
        this.everyPair = everyPair;
        this.slices = slices;
        this.floatAggregates = floatAggregates;
        this.nativeFloatAggregates = nativeFloatAggregates;
        this.nativeFloatExtrema = nativeFloatExtrema;
        this.floatPair = floatPair;
        this.floatDirect = floatDirect;
        this.completeFloat = completeFloat;
        this.floatParseResult = floatParseResult;
        this.floatParse = floatParse;
        this.stringBuilder = stringBuilder;
        this.formatHelpers = formatHelpers;
        this.upstream = upstream;
        this.floatFormat = floatFormat;
        this.floatIndexed = floatIndexed;
        this.floatArray = floatArray;
        this.numericProtocols = numericProtocols;
    }

    static SourceLibrarySymbols inspect(TypecheckResult checked, List<Diagnostic> diagnostics,
            LinkedIterator iterator, boolean sharedIteration, boolean sharedEmpty, boolean sharedTuple,
            boolean sharedSingleton, boolean publicSingleton, boolean optionalSingleton, boolean sharedCallable, boolean singletonMap,
            LinkedIterable iterable, ReifiedIterableMembers reifiedIterableMembers, boolean everyPair, LinkedArraySequenceSlices slices,
            LinkedNumericProtocols numericProtocols, Set<Tree.Declaration> staticForwarders,
            boolean floatAggregates, boolean floatPair, boolean floatDirect, boolean floatParseResult, boolean floatParse, boolean stringBuilder, boolean formatHelpers, boolean upstream, boolean floatFormat, boolean floatIndexed, boolean floatArray, boolean nativeFloatAggregates, boolean nativeFloatExtrema, boolean completeFloat, boolean entryTuple, boolean internalMap, boolean summary, boolean keyViews,
            boolean declarationContainers, boolean typeParameterMaps, boolean mapItems, boolean appliedInterface, boolean appliedClass,
            boolean iterableLoops, boolean openNominal, boolean iterableEnumerations, boolean iterableCompanion, boolean correspondenceCompanion,
            boolean searchableList, boolean searchableListRanges, boolean nativeThrowables, boolean predicateStreams,
            boolean iterableViews, boolean iterableNested, boolean iterableAccumulators, boolean iterableTables,
            boolean iterableMaterialization, boolean publicRanges, boolean callableSequences, boolean variadicSequences) {
        var symbols = new SourceLibrarySymbols(diagnostics, iterator, sharedIteration, sharedEmpty, sharedTuple,
                sharedSingleton, publicSingleton, optionalSingleton, sharedCallable, singletonMap, iterable, reifiedIterableMembers, everyPair, slices, numericProtocols, floatAggregates, floatPair, floatDirect, floatParseResult, floatParse, stringBuilder, formatHelpers, upstream, floatFormat, floatIndexed, floatArray, nativeFloatAggregates, nativeFloatExtrema, completeFloat);
        symbols.entryTuple = entryTuple;
        symbols.internalMap = internalMap;
        symbols.summary = summary;
        symbols.keyViews = keyViews;
        symbols.declarationContainers = declarationContainers;
        symbols.typeParameterMaps = typeParameterMaps;
        symbols.mapItems = mapItems;
        symbols.appliedInterface = appliedInterface;
        symbols.appliedClass = appliedClass;
        symbols.iterableLoops = iterableLoops;
        symbols.iterableEnumerations = iterableEnumerations;
        symbols.iterableCompanion = iterableCompanion;
        symbols.correspondenceCompanion = correspondenceCompanion;
        symbols.searchableList = searchableList;
        symbols.searchableListRanges = searchableListRanges;
        symbols.nativeThrowables = nativeThrowables;
        symbols.predicateStreams = predicateStreams;
        symbols.iterableViews = iterableViews;
        symbols.iterableNested = iterableNested;
        symbols.iterableAccumulators = iterableAccumulators;
        symbols.iterableTables = iterableTables;
        symbols.iterableMaterialization = iterableMaterialization;
        symbols.publicRanges = publicRanges;
        symbols.callableSequences = callableSequences;
        symbols.variadicSequences = variadicSequences;
        if (callableSequences)
            symbols.argumentSequences.select(checked.units().stream().map(unit -> unit.compilationUnit()).toList(), true, variadicSequences);
        if (iterableEnumerations) symbols.splitSeparators = LinkedIterableCardinality.storedSeparators(checked.units());
        symbols.openNominal = openNominal;
        for (var unit : checked.units()) {
            symbols.source = unit.sourceName();
            var syntax = unit.compilationUnit();
            var site = syntax.getDeclarations().isEmpty() ? syntax : syntax.getDeclarations().getFirst();
            symbols.packageName(unit.packageName(), site);
            if (symbols.windows)
                symbols.windowsPaths(unit.packageName(), syntax.getUnit().getFilename(), site);
            for (var declaration : unit.compilationUnit().getDeclarations()) {
                try {
                    if (staticForwarders.contains(declaration)) symbols.allocateOwner(unit.packageName(), declaration, false, Shape.VALUE);
                    else symbols.inventory(unit.packageName(), declaration);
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
        if (typeParameterMaps && members.getImportWildcard() == null
                && members.getImportMemberOrTypes().stream().allMatch(member -> member.getImportMemberOrTypeList() == null
                        && (LinkedTypeParameterMaps.importable(member.getDeclarationModel(), member.getUnit())
                            || openNominal && LinkedOpenNominal.importable(member.getDeclarationModel(), member.getUnit())
                            || appliedInterface && LinkedAppliedInterface.importable(member.getDeclarationModel(), member.getUnit())
                            || appliedClass && LinkedAppliedClass.importable(member.getDeclarationModel(), member.getUnit())
                            || name.equals(LinkedTypeParameterMaps.PKG)
                                && (LinkedDeclarationContainers.importable(member.getDeclarationModel(), member.getUnit())
                                    || member.getDeclarationModel() == EntryTupleMetamodelProduct.model(member.getUnit(), name, "Variance"))))) return;
        if (declarationContainers && members.getImportWildcard() == null
                && members.getImportMemberOrTypes().stream().allMatch(member -> member.getImportMemberOrTypeList() == null
                        && LinkedDeclarationContainers.importable(member.getDeclarationModel(), member.getUnit()))) return;
        if (entryTuple && members.getImportWildcard() == null
                && members.getImportMemberOrTypes().stream().allMatch(member -> member.getImportMemberOrTypeList() == null
                    && (name.equals("ceylon.language.meta.model")
                        && (List.of("Type", "TypeArgument").stream().anyMatch(symbol -> member.getDeclarationModel()
                            == EntryTupleMetamodelProduct.model(member.getUnit(), name, symbol))
                            || mapItems && LinkedMapItems.importable(member.getDeclarationModel(), member.getUnit())
                            || appliedInterface && LinkedAppliedInterface.importable(member.getDeclarationModel(), member.getUnit())
                            || appliedClass && LinkedAppliedClass.importable(member.getDeclarationModel(), member.getUnit()))
                        || name.equals("ceylon.language.meta.declaration") && member.getDeclarationModel()
                            == EntryTupleMetamodelProduct.model(member.getUnit(), name, "Variance")))) return;
        if (name.equals("ceylon.language") && members.getImportWildcard() == null
                && members.getImportMemberOrTypes().stream().allMatch(member ->
                    completeFloat && floatOwnerImport(member) || member.getImportMemberOrTypeList() == null
                    && (completeFloat && member.getDeclarationModel() == member.getUnit().getObjectDeclaration() || Set.of("String", "null", "print", "shared", "formal",
                            "default", "actual").contains(member.getDeclarationModel().getName()) || sharedIteration
                            && Set.of("Iterator", "Finished", "finished", "Integer", "Boolean", "true", "false", "variable")
                                    .contains(member.getDeclarationModel().getName())
                            || sharedCharacter && member.getDeclarationModel().getName().equals("Character")
                            || numericSingletons.stream().anyMatch(transport ->
                                    member.getDeclarationModel() == transport.element(member.getUnit()).getDeclaration())
                            || floatParseResult && member.getDeclarationModel()
                                    == member.getUnit().getLanguageModuleDeclaration("ParseException")
                            || floatParse && LinkedFloatParseResult.nullableParser(member.getDeclarationModel(), member.getUnit())
                            || floatFormat && member.getDeclarationModel() == member.getUnit().getLanguageModuleDeclaration("formatFloat")
                            || upstream && member.getDeclarationModel() == member.getUnit().getFloatDeclaration()
                            || floatIndexed && member.getDeclarationModel() == member.getUnit().getListDeclaration()
                            || floatArray && member.getDeclarationModel() == member.getUnit().getArrayDeclaration()
                            || stringBuilder && LinkedStringBuilder.importable(member.getDeclarationModel(), member.getUnit())
                            || numericProtocols.binaryName(member.getDeclarationModel()) != null
                            || numericProtocols.number() && comparisonDeclaration(member.getDeclarationModel())
                            || iterableMap && (member.getDeclarationModel() == iterable.owner
                                    || member.getDeclarationModel() == member.getUnit().getNullDeclaration())
                            || sharedEmpty && LinkedEmptySequence.languageOwner(member.getDeclarationModel(), member.getUnit())
                            || sharedTuple && (member.getDeclarationModel() == member.getUnit().getTupleDeclaration()
                                    || member.getDeclarationModel() == member.getUnit().getSequenceDeclaration())
                            || publicSingleton && LinkedSingleton.owner(member.getDeclarationModel(), member.getUnit())
                            || sharedCallable && member.getDeclarationModel() == member.getUnit().getCallableDeclaration()
                            || everyPair && (member.getDeclarationModel() == member.getUnit().getLanguageModuleDeclaration("everyPair")
                                    || member.getDeclarationModel() == member.getUnit().getAnythingType().getDeclaration())
                            || sharedSingleton && LinkedEmptyOrSingleton.declaration(member.getDeclarationModel(), member.getUnit())))) return;
        diagnose(imported, "Source libraries support imports from the supplied source packages and admitted language declarations");
    }

    private static boolean floatOwnerImport(Tree.ImportMemberOrType member) {
        var nested = member.getImportMemberOrTypeList();
        return member.getDeclarationModel() == member.getUnit().getFloatDeclaration()
                && nested != null && nested.getImportWildcard() == null
                && nested.getImportMemberOrTypes().stream().allMatch(slot ->
                        slot.getImportMemberOrTypeList() == null
                        && FloatDirectRuntimeProduct.staticDeclaration(slot.getDeclarationModel(), slot.getUnit()));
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
                    || klass.getExtendedType() != null && !(floatIndexed && LinkedFloatIndex.explicitObject(klass))
                    || klass.getParameterList() == null
                    || model.getSatisfiedTypes().size() > 1 && !numberParents(model))
                reject(klass, "Source library classes require a concrete nongeneric positional initializer and at most one source interface");
            var appliedParents = new ArrayList<TypeUse>();
            for (var edge : model.getSatisfiedTypes()) {
                var parent = edge.resolveAliases();
                if (internalMap && LinkedMapRuntime.face(parent, klass.getUnit()) != null)
                    reject(klass, "The selected Map and Collection runtime requires a linked implementation of its inherited defaults");
                if (!(parent.getDeclaration() instanceof Interface) || parent.involvesTypeParameters())
                    reject(klass, "Source library class satisfaction requires one closed source interface");
                var transport = LinkedSingleton.numericCursor(LinkedSingleton.carrier(parent, false, numericSingletons));
                if (transport != null && !(iterable.floatSource && transport == LinkedSingleton.Numeric.FLOAT))
                    reject(klass, "Linked Iterator<" + transport.logical + "> transport requires the runtime Singleton cursor");
                if (numericProtocols.binaryName(parent.getDeclaration()) != null
                        && !parent.getTypeArgumentList().getFirst().isExactly(model.getType()))
                    reject(klass, "Linked numeric protocol satisfaction requires the implementing class as its self type");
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

    private boolean numberParents(ClassOrInterface model) {
        if (!numericProtocols.number() || model.getSatisfiedTypes().size() != 2) return false;
        var unit = model.getUnit();
        var parents = model.getSatisfiedTypes().stream().map(Type::resolveAliases).map(Type::getDeclaration).toList();
        return parents.contains(unit.getLanguageModuleDeclaration("Number"))
                && parents.contains(unit.getLanguageModuleDeclaration("Exponentiable"));
    }

    private static boolean comparisonDeclaration(Declaration model) {
        return List.of("Comparison", "smaller", "equal", "larger").stream()
                .anyMatch(name -> model == model.getUnit().getLanguageModuleDeclaration(name));
    }

    private void memberShapes(Tree.Body body, Owner owner, ClassOrInterface model) {
        for (var statement : body.getStatements()) {
            if (statement instanceof Tree.AnyMethod method) {
                var declaration = method.getDeclarationModel();
                if (keyViews && LinkedKeyViews.optionalIdentityMethod(method)) boxedIdentityMethods.add(declaration);
                if (!declaration.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                        || declaration.isFormal() && !declaration.isShared())
                    reject(method, "Source library methods require one positional list without method type parameters");
                var inputs = new ArrayList<TypeUse>();
                boolean exported = owner.shared() && declaration.isShared();
                var slot = root(declaration);
                boolean binarySet = LanguageRuntime.BINARY.equals(numericProtocols.memberOwner(slot)) && slot.getName().equals("set");
                for (var parameter : method.getParameterLists().getFirst().getParameters()) {
                    var checked = parameter.getParameterModel();
                    boolean functional = sharedCallable && parameter instanceof Tree.FunctionalParameterDeclaration
                            && linkedCallable(checked.getModel().getTypedReference().getFullType(), parameter);
                    boolean inheritedBit = binarySet && checked == declaration.getFirstParameterList().getParameters().getLast()
                            && parameter instanceof Tree.ValueParameterDeclaration value
                            && value.getTypedDeclaration() instanceof Tree.AttributeDeclaration attribute
                            && attribute.getSpecifierOrInitializerExpression() == null;
                    if (checked.isDefaulted() && !inheritedBit || checked.isSequenced()
                            || !(parameter instanceof Tree.ValueParameterDeclaration && checked.getModel() instanceof Value) && !functional)
                        reject(parameter, "Source library methods require inline required reference parameters");
                    requireName(checked.getName(), false, parameter);
                    inputs.add(type(functional ? checked.getModel().getTypedReference().getFullType() : checked.getType(),
                            owner, model, exported, parameter));
                    parameters.add(checked.getModel());
                }
                member(declaration, method, owner, model, inputs, declaration.isDeclaredVoid() ? null : declaration.getType());
            } else if (statement instanceof Tree.AttributeGetterDefinition getter && floatIndexed
                    && LanguageRuntime.LIST.equals(LinkedFloatIndex.refinementOwner(getter.getDeclarationModel()))
                    && List.of("size", "lastIndex").contains(getter.getDeclarationModel().getName())) {
                var value = getter.getDeclarationModel();
                member(value, getter, owner, model, List.of(), value.getType());
            } else if (statement instanceof Tree.AttributeDeclaration attribute) {
                var value = attribute.getDeclarationModel();
                boolean counter = sharedIteration && value.isVariable() && !value.isShared() && model instanceof org.eclipse.ceylon.model.typechecker.model.Class
                        && value.getType().isExactly(attribute.getUnit().getIntegerType())
                        && attribute.getSpecifierOrInitializerExpression() != null
                        && !(attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression);
                if (value.isVariable() && !counter || value.isLate() || value.getSetter() != null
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
        throw new IllegalStateException("Unsupported scalar library getter " + kind);
    }

    private void member(Declaration declaration, Tree.Declaration syntax, Owner owner, ClassOrInterface model,
            List<TypeUse> inputs, Type type) {
        requireName(declaration.getName(), false, syntax);
        var result = type == null ? VOID : type(type, owner, model, owner.shared() && declaration.isShared(), syntax);
        var root = root(declaration);
        boolean iteratorNext = sharedIteration && root == iterator.next();
        boolean iterableIterator = iterableMap && root == iterable.iterator;
        var numericOwner = numericProtocols.memberOwner(root);
        var listOwner = floatIndexed ? LinkedFloatIndex.refinementOwner(declaration) : null;
        if (!iteratorNext && !iterableIterator && numericOwner == null && listOwner == null && !owners.containsKey(root.getContainer()))
            reject(syntax, "Source library refinement requires a supplied source declaration");
        if (iteratorNext) {
            var application = iterator.application(model.getType().getSupertype(iterator.owner()));
            if (application == null || type == null || !type.isExactly(application.result()))
                reject(syntax, "Linked Iterator.next requires the exact "
                        + (application == null ? "applied element" : application.logical()) + "|Finished result");
        }
        if (iterableIterator) {
            var applied = model.getType().getSupertype(iterable.owner);
            if (iterable.carrier(applied) == null || type == null
                    || !type.isExactly(applied.getTypedReference(iterable.iterator, List.of()).getType()))
                reject(syntax, "Linked Iterable.iterator requires the exact Iterator of the applied Element");
        }
        var name = declaration.getName();
        var javaName = declaration instanceof Value ? getter(name) : name;
        boolean callable = declaration.isShared() || !(syntax instanceof Tree.AttributeDeclaration attribute)
                || attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression;
        var rootOwner = listOwner != null ? listOwner : iteratorNext ? LanguageRuntime.ITERATOR : iterableIterator ? LanguageRuntime.ITERABLE
                : numericOwner != null ? numericOwner : owners.get(root.getContainer()).binaryName();
        members.put(declaration, new Member(owner.binaryName(), javaName, declaration.isShared(),
                name, result, inputs, rootOwner, root.getName(), callable));
        memberSites.put(declaration, syntax);
    }

    private boolean boxedIdentityBoundary(Node site) {
        var declaration = switch (site) {
            case Tree.AnyMethod method -> method.getDeclarationModel();
            case Tree.Parameter parameter -> parameter.getParameterModel().getDeclaration();
            default -> null;
        };
        return boxedIdentityMethods.contains(declaration);
    }

    private TypeUse type(Type input, Owner owner, ClassOrInterface model, boolean exported, Node site) {
        if (input.resolveAliases().getDeclaration() == site.getUnit().getCallableDeclaration()) {
            var signature = callableSignature(input, site.getUnit());
            if (LinkedArgumentSequences.registered(signature)) {
                var result = LinkedCallable.javaResult(signature);
                return new TypeUse(applied(LanguageRuntime.CALLABLE, List.of(result)), LanguageRuntime.CALLABLE,
                        input.asString(), Set.of(LanguageRuntime.CALLABLE, result));
            }
            if (signature == null)
                reject(site, iterable.collectDefault ? "Source libraries require a fixed unary callable with Integer or Integer? input and result"
                        : everyPair ? "Source libraries require a fixed unary Integer callable or an admitted fixed binary Boolean predicate"
                        : singletonMap ? "Source libraries support only fixed Integer(Integer) and Integer(Integer?) callable signatures"
                        : "Source libraries support only the fixed Integer(Integer) callable signature");
            if (!sharedCallable) reject(site, "Integer(Integer) source library signatures require the fixed-unary callable language runtime");
            var result = LinkedCallable.javaResult(signature);
            return new TypeUse(applied(LanguageRuntime.CALLABLE, List.of(result)), LanguageRuntime.CALLABLE, LinkedCallable.logical(signature),
                    Set.of(LanguageRuntime.CALLABLE, result));
        }
        var type = input.resolveAliases();
        var declaration = type.getDeclaration();
        var unit = site.getUnit();
        if (LinkedArgumentSequences.SEQUENCE.equals(argumentSequences.carrier(type, site)))
            return new TypeUse(LanguageRuntime.SEQUENTIAL, LanguageRuntime.SEQUENTIAL, type.asString(), Set.of(LanguageRuntime.SEQUENTIAL));
        if (publicRanges) {
            var range = LinkedPublicRanges.signature(type, unit);
            if (range != null) return range;
        }
        if (nativeThrowables) {
            var failure = LinkedNativeThrowables.concrete(declaration, unit);
            if (failure != null) return new TypeUse(failure.owner, failure.owner, type.asString(), Set.of(failure.owner));
            var throwable = "java.lang.Throwable";
            if (LinkedNativeThrowables.throwable(type, unit) || LinkedNativeThrowables.optionalThrowable(type, unit))
                return new TypeUse(throwable, throwable, type.asString(), Set.of(throwable));
            if (LinkedNativeThrowables.suppressed(type, unit))
                return new TypeUse(applied(LanguageRuntime.SEQUENTIAL, List.of(throwable)), LanguageRuntime.SEQUENTIAL,
                        type.asString(), Set.of(LanguageRuntime.SEQUENTIAL, throwable));
        }
        if (openNominal) {
            var application = LinkedOpenNominal.signature(type, unit);
            if (application != null) return application;
        }
        if (searchableList) {
            var application = LinkedSearchableList.signature(type, unit);
            if (application != null) return application;
        }
        if (iterableLoops) {
            var application = LinkedIterableLoops.signature(type, unit);
            if (application != null) return application;
        }
        if (iterableEnumerations) {
            var application = LinkedIterableCardinality.signature(type, unit, correspondenceCompanion);
            if (application != null) return application;
        }
        if (iterableViews) {
            var application = LinkedIterableViews.signature(type, unit);
            if (application != null) return application;
        }
        if (iterableNested) {
            var application = LinkedIterableNested.signature(type, unit);
            if (application != null) return application;
        }
        if (appliedClass) {
            var application = LinkedAppliedClass.signature(type, unit);
            if (application != null) return application;
        }
        if (appliedInterface) {
            var application = LinkedAppliedInterface.signature(type, unit);
            if (application != null) return application;
        }
        if (mapItems) {
            var itemsType = LinkedMapItems.signature(type, unit);
            if (itemsType != null) return itemsType;
        }
        if (typeParameterMaps) {
            var declarationType = LinkedTypeParameterMaps.signature(type, unit);
            if (declarationType != null) return declarationType;
        }
        if (declarationContainers) {
            var container = LinkedDeclarationContainers.signature(type, unit);
            if (container != null) return container;
        }
        if (keyViews) {
            var keyView = LinkedKeyViews.signature(type, unit);
            if (keyView != null) return keyView;
        }
        if (internalMap) {
            var collection = LinkedMapRuntime.signature(type, unit);
            if (collection != null) return collection;
        }
        if (iterableTables) {
            var table = LinkedIterableTables.signature(type, unit);
            if (table != null) return table;
        }
        if (iterableMaterialization) {
            var materialized = LinkedIterableMaterialization.signature(type, unit);
            if (materialized != null) return materialized;
        }
        if (entryTuple) {
            var kind = EntryTupleMetamodelProduct.component(type, unit);
            if (kind instanceof ScalarIr.OptionalReference optional) kind = optional.element();
            if (kind instanceof ScalarIr.Reference reference) {
                var binary = reference.binding();
                return new TypeUse(binary + (reference.equals(EntryTupleMetamodelProduct.CLOSED_TYPE) ? "<?>" : ""),
                        binary, type.asString(), Set.of(binary));
            }
            if (EntryTupleMetamodelProduct.entry(type, unit)
                    || internalMap && EntryTupleMetamodelProduct.optionalEntry(type, unit)) {
                var binary = EntryTupleMetamodelProduct.ENTRY_TYPE.binding();
                return new TypeUse(binary, binary, type.asString(), Set.of(binary));
            }
            if (EntryTupleMetamodelProduct.pair(type, unit)) {
                var binary = EntryTupleMetamodelProduct.PAIR_TYPE.binding();
                return new TypeUse(binary + "<?,?,?>", binary, input.asString(), Set.of(binary));
            }
        }
        if (completeFloat && declaration == unit.getObjectDeclaration())
            return new TypeUse("java.lang.Object", "java.lang.Object", "Object", Set.of("java.lang.Object"));
        if (floatParseResult && LinkedFloatParseResult.failure(type, unit)) {
            var failure = NominalRuntimeProduct.FAILURE;
            return new TypeUse(failure, failure, "ParseException", Set.of(failure));
        }
        if (floatParseResult && LinkedFloatParseResult.result(type, unit))
            return new TypeUse("java.lang.Object", "java.lang.Object", "Float|ParseException", Set.of("java.lang.Object"));
        var numericOwner = numericProtocols.binaryName(declaration);
        if (numericOwner != null) {
            boolean integer = numericProtocols.integerApplication(type);
            if (integer || numericProtocols.floatApplication(type)) {
                var arguments = type.getTypeArgumentList();
                var box = integer ? LanguageRuntime.INTEGER : LanguageRuntime.FLOAT;
                var name = integer ? "Integer" : "Float";
                return new TypeUse(applied(numericOwner, arguments.stream().map(ignored -> box).toList()),
                        numericOwner, applied(declaration.getName(), arguments.stream().map(ignored -> name).toList()),
                        Set.of(numericOwner, box));
            }
            if (type.getTypeArgumentList().size() == 2) {
                var exponent = type.getTypeArgumentList().getLast().resolveAliases();
                var numeric = (Interface) unit.getLanguageModuleDeclaration("Numeric");
                var witness = exponent.getSupertype(numeric);
                if (!(exponent.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class)
                        || !owners.containsKey(exponent.getDeclaration()) || !exponent.getTypeArgumentList().isEmpty()
                        || witness == null || !witness.getVarianceOverrides().isEmpty()
                        || !witness.getTypeArgumentList().getFirst().isExactly(exponent))
                    reject(site, "Linked Exponentiable requires an exact Numeric exponent source type");
            }
            var self = type.getTypeArgumentList().getFirst().resolveAliases();
            if (!type.getVarianceOverrides().isEmpty() || !(self.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class)
                    || !owners.containsKey(self.getDeclaration()) || !self.getDeclaration().getTypeParameters().isEmpty()
                    || !type.isExactly(self.getSupertype(declaration)))
                reject(site, "Linked numeric protocols require an exact source-library self type");
            var arguments = type.getTypeArgumentList().stream()
                    .map(argument -> type(argument, owner, model, exported, site)).toList();
            var references = new TreeSet<String>();
            arguments.forEach(argument -> references.addAll(argument.references()));
            references.add(numericOwner);
            return new TypeUse(applied(numericOwner, arguments.stream().map(TypeUse::javaName).toList()), numericOwner,
                    applied(declaration.getName(), arguments.stream().map(TypeUse::logical).toList()), references);
        }
        if (declaration == iterable.owner) {
            if (!iterableMap) reject(site, "Iterable source-library linkage requires the lazy Iterable.map language runtime");
            var applied = iterable.carrier(type);
            if (everyPair && applied == null) {
                var paired = LinkedPairs.iterable(type, unit);
                if (paired != null) {
                    var element = paired.arguments().getFirst();
                    var ownerName = element == ScalarIr.Kind.ERASED ? "java.lang.Object" : LanguageRuntime.CHARACTER;
                    return new TypeUse(applied(LanguageRuntime.ITERABLE, List.of(ownerName, LanguageRuntime.NULL_CLASS)),
                            LanguageRuntime.ITERABLE, "Iterable<" + LinkedCallable.predicateName(element) + ",Null>",
                            Set.of(LanguageRuntime.ITERABLE, ownerName, LanguageRuntime.NULL_CLASS));
                }
            }
            if (applied == null)
                reject(site, "Source libraries admit Iterable<Integer?,Null> or Iterable<Integer,Null>"
                        + (iterable.floatSource ? " or Iterable<Float,Null>" : "")
                        + (iterable.floatNonempty ? " or Iterable<Float,Nothing>" : ""));
            var nonempty = LinkedIterable.FLOAT_NONEMPTY.equals(applied) || LinkedIterable.INTEGER_NONEMPTY.equals(applied);
            var absent = nonempty ? "java.lang.Void" : LanguageRuntime.NULL_CLASS;
            var element = LinkedIterable.floatTransport(applied) ? LanguageRuntime.FLOAT : LanguageRuntime.INTEGER;
            var logical = LinkedIterable.floatTransport(applied) ? "Float"
                    : LinkedIterable.OPTIONAL.equals(applied) ? "Integer?" : "Integer";
            return new TypeUse(applied(LanguageRuntime.ITERABLE, List.of(element, absent)),
                    LanguageRuntime.ITERABLE, "Iterable<" + logical + "," + (nonempty ? "Nothing" : "Null") + ">",
                    Set.of(LanguageRuntime.ITERABLE, element, absent));
        }
        var singleton = publicSingleton ? LinkedSingleton.carrier(type, optionalSingleton, numericSingletons) : null;
        var transport = LinkedSingleton.numericSingleton(singleton);
        if (transport != null)
            return new TypeUse(applied(LanguageRuntime.SINGLETON_CLASS, List.of(transport.box.binding())), LanguageRuntime.SINGLETON_CLASS,
                    "Singleton<" + transport.logical + ">", Set.of(LanguageRuntime.SINGLETON_CLASS, transport.box.binding()));
        if (LinkedSingleton.OPTIONAL_SEQUENTIAL.equals(singleton))
            return new TypeUse(LanguageRuntime.SEQUENTIAL + "<?>", LanguageRuntime.SEQUENTIAL,
                    "Sequential<Integer?>", Set.of(LanguageRuntime.SEQUENTIAL));
        if (LinkedSingleton.singleton(singleton) || LinkedSingleton.OPTIONAL_SEQUENCE.equals(singleton)) {
            var ownerName = singleton.binding();
            var logical = LinkedSingleton.OPTIONAL_SEQUENCE.equals(singleton) ? "Sequence<Integer?>"
                    : LinkedSingleton.OPTIONAL_OWNER.equals(singleton) ? "Singleton<Integer?>" : "Singleton<Integer>";
            return new TypeUse(applied(ownerName, List.of(LanguageRuntime.INTEGER)), ownerName,
                    logical, Set.of(ownerName, LanguageRuntime.INTEGER));
        }
        if (sharedSingleton && LinkedEmptyOrSingleton.view(type))
            return new TypeUse(LanguageRuntime.SEQUENTIAL + "<?>", LanguageRuntime.SEQUENTIAL,
                    type.asString(), Set.of(LanguageRuntime.SEQUENTIAL));
        var tuple = sharedTuple ? LinkedTuple.carrier(type) : null;
        if (tuple != null) {
            var ownerName = tuple.binding();
            if (tuple.equals(LinkedTuple.TUPLE))
                return new TypeUse(applied(ownerName, List.of(LanguageRuntime.INTEGER, LanguageRuntime.INTEGER, LanguageRuntime.EMPTY)),
                        ownerName, "Tuple<Integer,Integer,Empty>", Set.of(ownerName, LanguageRuntime.INTEGER, LanguageRuntime.EMPTY));
            return new TypeUse(applied(ownerName, List.of(LanguageRuntime.INTEGER)),
                    ownerName, "Sequence<Integer>", Set.of(ownerName, LanguageRuntime.INTEGER));
        }
        var sequence = sharedEmpty ? LinkedEmptySequence.carrier(type) : null;
        if (sequence != null) {
            var ownerName = sequence.binding();
            return sequence.equals(LinkedEmptySequence.EMPTY) ? new TypeUse(ownerName, ownerName, "Empty", Set.of(ownerName))
                    : new TypeUse(applied(ownerName, List.of("java.lang.Void")), ownerName,
                            applied(ownerName, List.of("Nothing")), Set.of(ownerName, "java.lang.Void"));
        }
        if (predicateStreams) {
            var predicateSequence = LinkedIterablePredicates.sequenceSignature(type, unit);
            if (predicateSequence != null) return predicateSequence;
        }
        if (declaration == iterator.owner()) {
            if (!sharedIteration) reject(site, "Iterator source-library linkage requires the Iterator language runtime JAR");
            var element = iterator.application(type);
            if (element == null) reject(site, "Source libraries admit the exact applied " + iterator.admitted() + " protocol");
            return new TypeUse(applied(LanguageRuntime.ITERATOR, List.of(element.box())), LanguageRuntime.ITERATOR,
                    applied(LanguageRuntime.ITERATOR, List.of(element.logical())), Set.of(LanguageRuntime.ITERATOR, element.box()));
        }
        if (numericProtocols.number() && declaration == unit.getLanguageModuleDeclaration("Comparison"))
            return new TypeUse(LanguageRuntime.COMPARISON, LanguageRuntime.COMPARISON, "Comparison", Set.of(LanguageRuntime.COMPARISON));
        if (formatHelpers && LinkedRuntimeIteration.characterRange(type, unit)) {
            if (upstream) return new TypeUse(applied(LinkedRuntimeIteration.RANGE_OWNER, List.of(LanguageRuntime.CHARACTER)),
                    LinkedRuntimeIteration.RANGE_OWNER, "Range<Character>", Set.of(LinkedRuntimeIteration.RANGE_OWNER, LanguageRuntime.CHARACTER));
            return new TypeUse(applied(LanguageRuntime.ITERABLE, List.of(LanguageRuntime.CHARACTER, "java.lang.Void")),
                    LanguageRuntime.ITERABLE, "Range<Character>", Set.of(LanguageRuntime.ITERABLE, LanguageRuntime.CHARACTER));
        }
        if (LinkedStringBuilder.exact(type, unit)) {
            if (!stringBuilder) reject(site, "StringBuilder requires the verified StringBuilder runtime");
            var builder = LanguageRuntime.STRING_BUILDER;
            return new TypeUse(builder, builder, "StringBuilder", Set.of(builder));
        }
        if (summary && LinkedSummary.integerArray(type, unit)) {
            var array = FloatArrayRuntimeProduct.OWNER;
            return new TypeUse(applied(array, List.of(LanguageRuntime.INTEGER)), array, "Array<Integer>",
                    Set.of(array, LanguageRuntime.INTEGER));
        }
        if (floatArray && LinkedFloatArray.exact(type, unit)) {
            var array = FloatArrayRuntimeProduct.OWNER;
            return new TypeUse(applied(array, List.of(LanguageRuntime.FLOAT)), array, "Array<Float>",
                    Set.of(array, LanguageRuntime.FLOAT));
        }
        if (floatIndexed && LinkedFloatIndex.list(type, unit))
            return new TypeUse(applied(LanguageRuntime.LIST, List.of(LanguageRuntime.FLOAT)), LanguageRuntime.LIST,
                    "List<Float>", Set.of(LanguageRuntime.LIST, LanguageRuntime.FLOAT));
        if (type.isExactly(unit.getStringType())) return STRING;
        if (type.isExactly(unit.getOptionalType(unit.getStringType()))) return NULLABLE_STRING;
        if (keyViews && LinkedKeyViews.optionalInteger(type, unit) && boxedIdentityBoundary(site))
            return new TypeUse(LanguageRuntime.INTEGER, LanguageRuntime.INTEGER, "Integer?", Set.of(LanguageRuntime.INTEGER));
        if ((upstream || completeFloat || numericSingletons.contains(LinkedSingleton.Numeric.FLOAT)) && type.isExactly(unit.getFloatType())) return FLOAT;
        if (iterable.floatNonempty && type.isExactly(unit.getOptionalType(unit.getFloatType())))
            return new TypeUse(LanguageRuntime.FLOAT, LanguageRuntime.FLOAT, "Float?", Set.of(LanguageRuntime.FLOAT));
        if (floatFormat && LinkedFloatFormat.optionalCharacter(type, unit))
            return new TypeUse(LanguageRuntime.CHARACTER, LanguageRuntime.CHARACTER, "Character?", Set.of(LanguageRuntime.CHARACTER));
        if (numericSingletons.contains(LinkedSingleton.Numeric.BYTE) && type.isExactly(LinkedSingleton.Numeric.BYTE.element(unit))) return BYTE;
        if (sharedIteration) {
            if (type.isExactly(unit.getIntegerType())) return INTEGER;
            if (type.isExactly(unit.getBooleanType())) return BOOLEAN;
            if (sharedCharacter && type.isExactly(unit.getCharacterType())) return CHARACTER;
            for (var element : iterator.elements()) {
                if (type.isExactly(element.type()))
                    return new TypeUse(element.box(), element.box(), element.logical(), Set.of(element.box()));
                if (type.isExactly(element.result()))
                    return new TypeUse("java.lang.Object", "java.lang.Object", element.logical() + "|Finished", Set.of("java.lang.Object"));
            }
            if (type.getDeclaration() == unit.getLanguageModuleDeclaration("Finished"))
                return new TypeUse(LanguageRuntime.FINISHED, LanguageRuntime.FINISHED, "Finished", Set.of(LanguageRuntime.FINISHED));
        }
        if (declaration instanceof TypeParameter parameter && parameter.getContainer() == model
                && model instanceof Interface)
            return new TypeUse(parameter.getName(), "java.lang.Object",
                    owners.get(model).binaryName() + "#" + model.getTypeParameters().indexOf(parameter), Set.of());
        var target = owners.get(declaration);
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
        var occupied = new HashMap<String, Declaration>();
        for (var parent : model.getSatisfiedTypes())
            for (var inherited : parent.getDeclaration().getMembers()) {
                var member = members.get(inherited);
                if (member == null || !member.shared()) continue;
                signature(occupied, erased(member), inherited, owner.syntax());
                if (inherited instanceof Function method) {
                    var reference = parent.getTypedReference(method, List.of());
                    var parameters = method.getFirstParameterList().getParameters().stream()
                            .map(parameter -> type(reference.getTypedParameter(parameter).getFullType(),
                                    owner, model, owner.shared(), owner.syntax()).erasure()).toList();
                    signature(occupied, signature(member.javaName(), parameters), inherited, owner.syntax());
                }
            }
        if (numericProtocols.number() && model.getSatisfiedTypes().stream()
                .anyMatch(parent -> numericProtocols.binaryName(parent.getDeclaration()) != null)) {
            // Use exact inherited applications to reserve both the erased slot and its typed implementation.
            // The checker gives both paths through Numeric the same refinement identity.
            for (var applied : model.getType().getSupertypes()) {
                if (applied.getDeclaration() == model) continue;
                for (var declared : applied.getDeclaration().getMembers()) {
                    if (!(declared instanceof TypedDeclaration member) || numericProtocols.memberOwner(member) == null)
                        continue;
                    var name = LinkedNumericProtocols.javaName(member);
                    signature(occupied, signature(name, LinkedNumericProtocols.erasedParameters(member)), member, owner.syntax());
                    if (member instanceof Function method) {
                        var reference = applied.getTypedReference(method, List.of());
                        var parameters = method.getFirstParameterList().getParameters().stream()
                                .map(parameter -> type(reference.getTypedParameter(parameter).getFullType(), owner, model,
                                        owner.shared(), owner.syntax()).erasure()).toList();
                        signature(occupied, signature(name, parameters), member, owner.syntax());
                    }
                }
            }
        }
        for (var actual : model.getMembers()) {
            var member = members.get(actual);
            if (member == null || !member.callable()) continue;
            var syntax = memberSites.get(actual);
            signature(occupied, erased(member), actual, syntax);
            var root = root(actual);
            if (root != actual) {
                if (floatIndexed && LinkedFloatIndex.refinementOwner(actual) != null) continue;
                if (sharedIteration && root == iterator.next() || iterableMap && root == iterable.iterator) continue;
                if (numericProtocols.memberOwner(root) != null) {
                    signature(occupied, signature(member.javaName(), LinkedNumericProtocols.erasedParameters(root)), actual, syntax);
                    continue;
                }
                signature(occupied, erased(members.get(root)), actual, syntax);
                var inherited = model.getType().getTypedReference((TypedDeclaration)root, List.of()).getType();
                requireJavaApplication(((TypedDeclaration)actual).getType(), inherited, syntax,
                        "Source library refinement requires a Java-compatible applied result");
            }
        }
    }

    private void requireJavaApplication(Type source, Type expected, Node site, String message) {
        var target = expected.resolveAliases();
        if (publicRanges && LinkedPublicRanges.carrier(target, site.getUnit()) != null) {
            if (!LinkedPublicRanges.transport(source, target, site.getUnit())) reject(site, message);
            return;
        }
        if (iterableMaterialization && (LinkedIterableMaterialization.chunk(target, site.getUnit()) != null
                || LinkedIterableMaterialization.sortedElement(target, site.getUnit()) != null
                    && LinkedIterableMaterialization.sortedElement(source, site.getUnit()) != null)) {
            if (!LinkedIterableMaterialization.transport(source, target, site.getUnit())) reject(site, message);
            return;
        }
        if (iterableViews && LinkedIterableViews.stream(target, site.getUnit()) != null) {
            if (!LinkedIterableViews.transport(source, target, site.getUnit())
                    && !(iterableNested && LinkedIterableNested.transport(source, target, site.getUnit())))
                reject(site, message + ": requires the exact registered view element");
            return;
        }
        if (iterableNested && LinkedIterableNested.streamResult(target, site.getUnit()) != null) {
            if (!LinkedIterableNested.transport(source, target, site.getUnit())) reject(site, message);
            return;
        }
        if (internalMap && LinkedMapRuntime.signature(target, site.getUnit()) != null
                || declarationContainers && LinkedDeclarationContainers.signature(target, site.getUnit()) != null
                || typeParameterMaps && LinkedTypeParameterMaps.signature(target, site.getUnit()) != null
                || openNominal && LinkedOpenNominal.signature(target, site.getUnit()) != null) {
            if (!source.isSubtypeOf(target)) reject(site, message);
            return;
        }
        if (iterableMap && target.getDeclaration() == iterable.owner) {
            if (everyPair && LinkedPairs.iterable(target, site.getUnit()) != null) {
                if (!source.isExactly(target)) reject(site, message + ": requires the exact paired Iterable carrier");
                return;
            }
            var actual = iterableReceiver(source);
            if (actual == null || iterable.carrier(target) == null || !source.isSubtypeOf(target))
                reject(site, message + ": requires a projected Iterable carrier");
            return;
        }
        if (sharedEmpty && LinkedEmptySequence.CURSOR.equals(LinkedEmptySequence.carrier(target))) {
            if (!LinkedEmptySequence.CURSOR.equals(LinkedEmptySequence.carrier(source))) reject(site, message);
            return;
        }
        if (target.getDeclaration() == iterator.owner()) {
            var view = source.resolveAliases().getSupertype(iterator.owner());
            var application = iterator.application(target);
            var actual = iterator.application(view);
            if (application == null || application != actual && !(optionalSingleton && actual != null
                    && application.box().equals(actual.box()) && view.isSubtypeOf(target)))
                reject(site, message + ": expected explicit " + iterator.admitted() + " transport");
            return;
        }
        if (target.getTypeArgumentList().isEmpty() || !owners.containsKey(target.getDeclaration())
                && numericProtocols.binaryName(target.getDeclaration()) == null) return;
        var view = source.resolveAliases().getSupertype(target.getDeclaration());
        if (view == null || !sameJavaType(view, target))
            reject(site, message + ": " + source.asString() + " cannot be represented as " + expected.asString());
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

    private void checkedCollectingBody(Function method, Runnable body) {
        boolean saved = iterableLoopArgument;
        boolean previousCollector = nestedCollectingBody;
        boolean previousSummary = summaryArgument;
        nestedCollectingBody = iterableNested
                && LinkedIterableNested.callback(method.getTypedReference().getFullType(), method.getUnit()) != null;
        iterableLoopArgument |= nestedCollectingBody;
        summaryArgument |= iterableAccumulators
                && LinkedIterableAccumulators.callback(method.getTypedReference().getFullType(), method.getUnit(), true) != null;
        if (iterableNested && LinkedIterableNested.localCollector(method))
            method.getFirstParameterList().getParameters().forEach(parameter -> parameters.add(parameter.getModel()));
        try { body.run(); }
        finally {
            iterableLoopArgument = saved;
            nestedCollectingBody = previousCollector;
            summaryArgument = previousSummary;
        }
    }

    private void statements(Tree.Body body, Type returnType) {
        for (var statement : body.getStatements()) {
            if (statement instanceof Tree.Declaration && returnType != null
                    && !(sharedCallable && statement instanceof Tree.AttributeDeclaration)
                    && !(statement instanceof CustomTree.GuardedVariable guarded && collectingGuard(guarded))
                    && !(iterableNested && statement instanceof Tree.AnyMethod method
                        && LinkedIterableNested.localCollector(method.getDeclarationModel())))
                reject(statement, "Source library bodies do not support local declarations");
            switch (statement) {
                case CustomTree.GuardedVariable guarded when collectingGuard(guarded) -> parameters.add(guarded.getDeclarationModel());
                case Tree.MethodDefinition method -> checkedCollectingBody(method.getDeclarationModel(),
                        () -> statements(method.getBlock(), method.getDeclarationModel().getType()));
                case Tree.AttributeGetterDefinition getter when floatIndexed
                        && LanguageRuntime.LIST.equals(LinkedFloatIndex.refinementOwner(getter.getDeclarationModel())) ->
                    statements(getter.getBlock(), getter.getDeclarationModel().getType());
                case Tree.MethodDeclaration method -> {
                    if (method.getSpecifierExpression() != null)
                        checkedCollectingBody(method.getDeclarationModel(), () -> typedExpression(
                                method.getSpecifierExpression().getExpression(), method.getDeclarationModel().getType()));
                }
                case Tree.AttributeDeclaration attribute -> {
                    if (returnType != null) {
                        var local = attribute.getDeclarationModel();
                        var initializer = attribute.getSpecifierOrInitializerExpression();
                        var type = local.getType();
                        var unit = attribute.getUnit();
                        boolean storedGroupedValue = iterableTables && !local.isVariable()
                                && initializer instanceof Tree.SpecifierExpression
                                && !(initializer instanceof Tree.LazySpecifierExpression)
                                && groupedOptionalRead(initializer.getExpression());
                        boolean integer = type.isExactly(unit.getIntegerType());
                        boolean linkedValue = floatArray && type.isExactly(unit.getFloatType())
                                || argumentSequences.value(local) && (LinkedArgumentSequences.sequence(type, unit)
                                        || LinkedArgumentSequences.optionalInteger(type, unit))
                                || completeFloat && type.isExactly(unit.getObjectType())
                                || correspondenceCompanion && LinkedIterableLoops.array(type, unit)
                                || searchableList && (LinkedSearchableList.array(type, unit) != null
                                        || LinkedSearchableList.empty(type))
                                || iterableViews && LinkedIterableViews.stream(type, unit) != null
                                || iterableNested && LinkedIterableNested.streamResult(type, unit) != null
                                || iterableTables && LinkedIterableTables.signature(type, unit) != null
                                || iterableMaterialization && LinkedIterableMaterialization.signature(type, unit) != null
                                || publicRanges && LinkedPublicRanges.signature(type, unit) != null
                                || iterableTables && EntryTupleMetamodelProduct.pair(type, unit)
                                || storedGroupedValue
                                || predicateStreams && (LinkedIterablePredicates.sequence(type, unit) || LinkedIterablePredicates.tuple(type))
                                || nativeThrowables && (LinkedNativeThrowables.concrete(type.getDeclaration(), unit) != null
                                        || LinkedNativeThrowables.throwable(type, unit) || LinkedNativeThrowables.optionalThrowable(type, unit)
                                        || LinkedNativeThrowables.suppressed(type, unit));
                        if (correspondenceCompanion && initializer != null
                                && initializer.getExpression().getTerm() instanceof Tree.InvocationExpression call) {
                            var lookup = LinkedCorrespondenceCompanion.call(call);
                            linkedValue |= lookup != null && lookup.lookup();
                        }
                        if (searchableListRanges && initializer != null && inclusionIndex(initializer.getExpression().getTerm())) {
                            linkedValue = true;
                            inclusionResults.add(local);
                        }
                        boolean storedSeparator = splitSeparators != null
                                && (splitSeparators.predicates().contains(local)
                                    || splitSeparators.characterCaptures().contains(local));
                        boolean mapDefault = internalMap && type.resolveAliases().isUnion() && initializer != null
                                && initializer.getExpression().getTerm() instanceof Tree.InvocationExpression call
                                && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                                && LinkedMapRuntime.slot(member) == LinkedMapRuntime.Slot.DEFAULT;
                        if (!(integer || !local.isVariable() && (linkedValue || storedSeparator || linkedCallable(type, attribute)
                                || iterableMap && projectedStreamLocal(type)
                                || declarationContainers && LinkedDeclarationContainers.signature(type, unit) != null
                                || typeParameterMaps && LinkedTypeParameterMaps.signature(type, unit) != null
                                || openNominal && LinkedOpenNominal.signature(type, unit) != null
                                || appliedClass && LinkedAppliedClass.characterSequence(type, unit) != null
                                || internalMap && (mapDefault || LinkedMapRuntime.signature(type, unit) != null
                                        || type.isExactly(unit.getOptionalType(unit.getIntegerType()))
                                                && local.getContainer() instanceof Function function
                                                && LinkedMapRuntime.inSignature(function))))
                                || initializer == null || initializer instanceof Tree.LazySpecifierExpression)
                            reject(attribute, completeFloat
                                    ? "Source library locals require an initialized Integer or an immutable admitted Float, Object, collection, cursor or callable"
                                    : floatArray
                                    ? "Source library locals require an initialized Integer or an immutable admitted Float, collection, cursor or callable"
                                    : iterableMap ? "Source library locals require an initialized Integer, fixed Integer callable or immutable projected Iterable or Iterator"
                                    : "Source library locals require an initialized Integer or fixed Integer(Integer) value");
                        parameters.add(local);
                        if (storedGroupedValue) groupedSequenceValues.add(local);
                    }
                    if (attribute.getSpecifierOrInitializerExpression() != null) {
                        var saved = iterableLoopArgument;
                        var previousSummary = summaryArgument;
                        if (splitSeparators != null && splitSeparators.predicates().contains(attribute.getDeclarationModel()))
                            iterableLoopArgument = true;
                        if (iterableNested && !attribute.getDeclarationModel().isVariable()
                                && LinkedIterableNested.callback(attribute.getDeclarationModel().getType(), attribute.getUnit()) != null)
                            iterableLoopArgument = true;
                        if (iterableAccumulators && !attribute.getDeclarationModel().isVariable()
                                && LinkedIterableAccumulators.callback(attribute.getDeclarationModel().getType(), attribute.getUnit(), true) != null)
                            summaryArgument = true;
                        try {
                            typedExpression(attribute.getSpecifierOrInitializerExpression().getExpression(),
                                    attribute.getDeclarationModel().getType());
                        } finally {
                            iterableLoopArgument = saved;
                            summaryArgument = previousSummary;
                        }
                    }
                }
                case Tree.ExpressionStatement effect -> expression(effect.getExpression());
                case Tree.SpecifierStatement assignment when sharedIteration && !assignment.getRefinement() -> {
                    expression(assignment.getBaseMemberExpression());
                    expression(assignment.getSpecifierExpression().getExpression());
                }
                case Tree.Return result -> {
                    if (result.getExpression() != null) typedExpression(result.getExpression(), Objects.requireNonNull(returnType));
                }
                case Tree.Throw raised when nativeThrowables && raised.getExpression() != null -> expression(raised.getExpression());
                case Tree.TryCatchStatement attempt when nativeThrowables && attempt.getTryClause().getResourceList() == null
                        && attempt.getFinallyClause() == null -> {
                    statements(attempt.getTryClause().getBlock(), returnType);
                    for (var handler : attempt.getCatchClauses()) {
                        parameters.add(handler.getCatchVariable().getVariable().getDeclarationModel());
                        statements(handler.getBlock(), returnType);
                    }
                }
                case Tree.ForStatement loop when loop.getForClause().getForIterator() instanceof Tree.ValueIterator iterator
                        && registeredTraversal(iterator.getSpecifierExpression().getExpression().getTypeModel(), loop.getUnit()) -> {
                    var source = iterator.getSpecifierExpression().getExpression();
                    expression(source);
                    var element = iterator.getVariable().getDeclarationModel();
                    parameters.add(element);
                    boolean groupSequence = iterableTables && LinkedIterableTables.sequenceElement(source.getTypeModel(), loop.getUnit()) != null
                            || iterableMaterialization && LinkedIterableMaterialization.sortedElement(source.getTypeModel(), loop.getUnit()) != null;
                    if (groupSequence) groupedSequenceValues.add(element);
                    try { statements(loop.getForClause().getBlock(), returnType); }
                    finally { if (groupSequence) groupedSequenceValues.remove(element); }
                    if (loop.getElseClause() != null) statements(loop.getElseClause().getBlock(), returnType);
                }
                case Tree.IfStatement conditional when sharedIteration -> {
                    for (var condition : conditional.getIfClause().getConditionList().getConditions()) {
                        if (condition instanceof Tree.BooleanCondition test) expression(test.getExpression());
                        else {
                            var variable = condition instanceof Tree.IsCondition test ? test.getVariable()
                                    : condition instanceof Tree.ExistsCondition test ? test.getVariable()
                                    : condition instanceof Tree.NonemptyCondition test && (slices.viewGuard(test)
                                            || iterableMaterialization && LinkedIterableMaterialization.sortedGuard(test)) ? test.getVariable() : null;
                            if (!(variable instanceof Tree.Variable value) || value.getSpecifierExpression() == null)
                                reject(condition, "Source-library cursor guards require an explicit value binding");
                            var value = (Tree.Variable) variable;
                            expression(value.getSpecifierExpression().getExpression());
                            parameters.add(value.getDeclarationModel());
                        }
                    }
                    statements(conditional.getIfClause().getBlock(), returnType);
                    if (conditional.getElseClause() != null) statements(conditional.getElseClause().getBlock(), returnType);
                }
                default -> reject(statement, "Unsupported source-library statement");
            }
        }
    }

    private boolean collectingGuard(CustomTree.GuardedVariable variable) {
        var conditions = variable.getConditionList().getConditions();
        if (!nestedCollectingBody || conditions.size() != 1 || !(conditions.getFirst() instanceof Tree.ExistsCondition exists)
                || exists.getNot() || !(exists.getVariable() instanceof Tree.Variable binding)
                || binding.getSpecifierExpression() == null) return false;
        var unit = variable.getUnit();
        return binding.getSpecifierExpression().getExpression().getTypeModel().isExactly(unit.getOptionalType(unit.getIntegerType()));
    }
    private void floatArguments(Tree.InvocationExpression call, List<org.eclipse.ceylon.model.typechecker.model.Parameter> formals) {
        var written = CheckedArguments.written(call, formals);
        if (written == null || written.size() != formals.size()) reject(call, "Linked Float calls require specified arguments");
        written.values().forEach(this::expression);
    }

    private Tree.Expression floatUnaryArgument(Tree.InvocationExpression call, String message) {
        if (completeFloat && call.getNamedArgumentList() != null) {
            var supplied = CheckedArguments.single(call);
            if (supplied == null) reject(call, message);
            return supplied;
        }
        return unaryArgument(call, message).getExpression();
    }

    private void typedExpression(Tree.Expression expression, Type expected) {
        expression(expression);
        requireJavaApplication(expression.getTypeModel(), expected, expression,
                "Source library expression requires a Java-compatible applied type");
    }
    private boolean registeredTraversal(Type type, Unit unit) {
        if (hasLinkedIterableReceiver(type, unit)) return true;
        if (publicRanges && LinkedPublicRanges.carrier(type, unit) != null) return true;
        if (iterableMaterialization && (LinkedIterableMaterialization.chunk(type, unit) != null
                || LinkedIterableMaterialization.sortedElement(type, unit) != null)) return true;
        if (predicateStreams && LinkedIterablePredicates.sequence(type, unit)) return true;
        if (iterableViews && LinkedIterableViews.stream(type, unit) != null) return true;
        if (iterableNested && LinkedIterableNested.stream(type, unit) != null) return true;
        if (iterableCompanion) {
            var stream = LinkedIterableCardinality.stream(type, unit, correspondenceCompanion);
            if (stream != null && (stream.box().equals(LanguageRuntime.CHARACTER) && !stream.nonempty()
                    || correspondenceCompanion && (stream.element().isExactly(unit.getOptionalType(unit.getCharacterType()))
                        || stream.element().isExactly(unit.getOptionalType(unit.getIntegerType()))))) return true;
        }
        return iterableTables && LinkedIterableTables.sequenceElement(type, unit) != null
                || internalMap && (LinkedMapRuntime.face(type, unit, typeParameterMaps) != null
                || typeParameterMaps && LinkedTypeParameterMaps.sequenceElement(type, unit) != null
                || mapItems && LinkedMapItems.traversalElement(type, unit) != null
                || keyViews && LinkedKeyViews.face(type, unit) == LinkedKeyViews.SET
                || declarationContainers && LinkedDeclarationContainers.sequenceElement(type, unit) != null);
    }

    private boolean groupedOptionalRead(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        if (!term.getUnit().getNullType().isSubtypeOf(term.getTypeModel())) return false;
        return term instanceof Tree.QualifiedMemberExpression member
                    && ("first".equals(LinkedIterableTables.sequenceProperty(member))
                        || iterableMaterialization && "first".equals(LinkedIterableMaterialization.sortedProperty(member)))
                || term instanceof Tree.IndexExpression index && (LinkedIterableTables.sequenceIndex(index)
                        || iterableMaterialization && LinkedIterableMaterialization.sortedIndex(index))
                || term instanceof Tree.BaseMemberExpression read && groupedSequenceValues.contains(read.getDeclaration());
    }

    private static boolean rangeIndexed(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        return term instanceof Tree.IndexExpression index && LinkedPublicRanges.indexed(index);
    }

    private void expression(Tree.Term term) {
        switch (term) {
            case Tree.Expression expression -> expression(expression.getTerm());
            case Tree.StringLiteral ignored -> {}
            case Tree.This ignored -> {}
            case Tree.NaturalLiteral ignored when sharedIteration -> {}
            case Tree.FloatLiteral ignored when numericSingletons.contains(LinkedSingleton.Numeric.FLOAT) -> {}
            case Tree.CharLiteral ignored when sharedCharacter -> {}
            case Tree.NegativeOp negative when sharedIteration -> expression(negative.getTerm());
            case Tree.SumOp sum when sharedIteration -> { expression(sum.getLeftTerm()); expression(sum.getRightTerm()); }
            case Tree.DifferenceOp difference when numericProtocols.additive() -> {
                expression(difference.getLeftTerm());
                expression(difference.getRightTerm());
            }
            case Tree.ArithmeticOp operation when numericProtocols.number()
                    && operation.getLeftTerm().getTypeModel().isExactly(term.getUnit().getIntegerType())
                    && operation.getRightTerm().getTypeModel().isExactly(term.getUnit().getIntegerType()) -> {
                expression(operation.getLeftTerm());
                expression(operation.getRightTerm());
            }
            case Tree.CompareOp comparison when iterableAccumulators && summaryArgument
                    && comparison.getLeftTerm().getTypeModel().isExactly(comparison.getRightTerm().getTypeModel())
                    && (comparison.getLeftTerm().getTypeModel().isExactly(term.getUnit().getIntegerType())
                        || comparison.getLeftTerm().getTypeModel().isExactly(term.getUnit().getCharacterType())) -> {
                expression(comparison.getLeftTerm());
                expression(comparison.getRightTerm());
            }
            case Tree.CompareOp comparison when floatDirect
                    && comparison.getLeftTerm().getTypeModel().isExactly(term.getUnit().getFloatType())
                    && comparison.getRightTerm().getTypeModel().isExactly(term.getUnit().getFloatType()) -> {
                expression(comparison.getLeftTerm());
                expression(comparison.getRightTerm());
            }
            case Tree.ComparisonOp comparison when numericProtocols.number()
                    && comparison.getLeftTerm().getTypeModel().isExactly(term.getUnit().getIntegerType())
                    && comparison.getRightTerm().getTypeModel().isExactly(term.getUnit().getIntegerType()) -> {
                expression(comparison.getLeftTerm());
                expression(comparison.getRightTerm());
            }
            case Tree.BinaryOperatorExpression comparison when declarationContainers
                    && (comparison instanceof Tree.IdenticalOp || comparison instanceof Tree.EqualityOp)
                    && LinkedDeclarationContainers.equality(comparison) -> {
                expression(comparison.getLeftTerm());
                expression(comparison.getRightTerm());
            }
            case Tree.EqualityOp comparison when openNominal && LinkedOpenNominal.equality(comparison) -> {
                expression(comparison.getLeftTerm()); expression(comparison.getRightTerm());
            }
            case Tree.EqualOp comparison when sharedIteration -> { expression(comparison.getLeftTerm()); expression(comparison.getRightTerm()); }
            case Tree.NotEqualOp comparison when predicateStreams && iterableLoopArgument
                    || keyViews
                    && LinkedKeyViews.face(comparison.getLeftTerm().getTypeModel(), term.getUnit()) == LinkedKeyViews.SET -> {
                expression(comparison.getLeftTerm());
                expression(comparison.getRightTerm());
            }
            case Tree.IfExpression selected when summaryArgument || iterableLoopArgument
                    || iterableTables && selected.getIfClause().getConditionList().getConditions().stream()
                            .allMatch(LinkedIterableTables::optionalSequenceTest)
                    || iterableMaterialization && selected.getIfClause().getConditionList().getConditions().stream().allMatch(condition ->
                            condition instanceof Tree.NonemptyCondition test && LinkedIterableMaterialization.sortedGuard(test))
                    || searchableListRanges && selected.getIfClause().getConditionList().getConditions().stream().anyMatch(condition ->
                            condition instanceof Tree.ExistsCondition exists && exists.getVariable() instanceof Tree.Variable variable
                                    && variable.getSpecifierExpression() != null
                                    && inclusionIndex(variable.getSpecifierExpression().getExpression())) -> {
                for (var condition : selected.getIfClause().getConditionList().getConditions()) {
                    if (condition instanceof Tree.BooleanCondition test) {
                        expression(test.getExpression());
                    } else if (condition instanceof Tree.ExistsCondition exists && !exists.getNot()
                            && exists.getVariable() instanceof Tree.Variable value && value.getSpecifierExpression() != null) {
                        expression(value.getSpecifierExpression().getExpression());
                        parameters.add(value.getDeclarationModel());
                    } else if (iterableMaterialization && condition instanceof Tree.NonemptyCondition test
                            && LinkedIterableMaterialization.sortedGuard(test)) {
                        var value = (Tree.Variable) test.getVariable();
                        expression(value.getSpecifierExpression().getExpression());
                        parameters.add(value.getDeclarationModel());
                    } else if (iterableLoopArgument && condition instanceof Tree.IsCondition test && !test.getNot()
                            && test.getType().getTypeModel().isExactly(test.getUnit().getStringType())
                            && test.getVariable().getSpecifierExpression() != null
                            && LinkedIterableLoops.mixed(test.getVariable().getSpecifierExpression().getExpression().getTypeModel(), test.getUnit())) {
                        var value = test.getVariable();
                        expression(value.getSpecifierExpression().getExpression());
                        parameters.add(value.getDeclarationModel());
                    } else reject(condition, "Callback condition requires an admitted Boolean, exists or type binding");
                }
                expression(selected.getIfClause().getExpression());
                expression(selected.getElseClause().getExpression());
            }
            case Tree.DefaultOp defaulted when summaryArgument || iterableLoopArgument
                    || iterableTables && groupedOptionalRead(defaulted.getLeftTerm())
                    || publicRanges && rangeIndexed(defaulted.getLeftTerm())
                    || keyViews && LinkedKeyViews.optionalIdentity(defaulted.getLeftTerm())
                    || searchableListRanges && inclusionIndex(defaulted.getLeftTerm()) -> {
                expression(defaulted.getLeftTerm());
                expression(defaulted.getRightTerm());
            }
            case Tree.Nonempty test when iterableMaterialization
                    && LinkedIterableMaterialization.sortedElement(test.getTerm().getTypeModel(), test.getUnit()) != null
                    -> expression(test.getTerm());
            case Tree.IdenticalOp comparison when sharedEmpty -> { expression(comparison.getLeftTerm()); expression(comparison.getRightTerm()); }
            case Tree.AndOp and when sharedEmpty || correspondenceCompanion
                    && (LinkedCorrespondenceCompanion.predicate(and.getLeftTerm())
                        || LinkedCorrespondenceCompanion.predicate(and.getRightTerm())) -> {
                expression(and.getLeftTerm());
                expression(and.getRightTerm());
            }
            case Tree.IsOp test when sharedEmpty && LinkedEmptySequence.emptyTest(test.getTerm().getTypeModel(), test.getType().getTypeModel())
                    || sharedSingleton && LinkedEmptyOrSingleton.emptyTest(test.getTerm().getTypeModel(), test.getType().getTypeModel())
                    || publicRanges && LinkedPublicRanges.test(test.getTerm().getTypeModel(), test.getType().getTypeModel(), test.getUnit()) != null
                    -> expression(test.getTerm());
            case Tree.RangeOp span when publicRanges && LinkedPublicRanges.element(span.getTypeModel(), span.getUnit()) != null -> {
                expression(span.getLeftTerm());
                expression(span.getRightTerm());
            }
            case Tree.SegmentOp measure when publicRanges && LinkedPublicRanges.element(measure.getTypeModel(), measure.getUnit()) != null -> {
                expression(measure.getLeftTerm());
                expression(measure.getRightTerm());
            }
            case Tree.IndexExpression index when variadicSequences && LinkedArgumentSequences.slice(index) != null -> {
                expression(index.getPrimary());
                LinkedArgumentSequences.slice(index).bounds().forEach(this::expression);
            }
            case Tree.IndexExpression index when callableSequences && argumentSequences.sequenceValue(index.getPrimary())
                    && LinkedArgumentSequences.index(index) -> {
                expression(index.getPrimary());
                expression(((Tree.Element) index.getElementOrRange()).getExpression());
            }
            case Tree.IndexExpression index when publicRanges && LinkedPublicRanges.indexed(index) -> {
                expression(index.getPrimary());
                expression(((Tree.Element) index.getElementOrRange()).getExpression());
            }
            case Tree.IndexExpression index when publicRanges && LinkedPublicRanges.slice(index) != null -> {
                expression(index.getPrimary());
                LinkedPublicRanges.slice(index).bounds().forEach(this::expression);
            }
            case Tree.IndexExpression index when declarationContainers && LinkedDeclarationContainers.index(index) -> {
                expression(index.getPrimary());
                expression(((Tree.Element) index.getElementOrRange()).getExpression());
            }
            case Tree.ClassLiteral literal when typeParameterMaps && LinkedTypeParameterMaps.literal(literal) != null -> {}
            case Tree.InterfaceLiteral literal when appliedInterface && LinkedAppliedInterface.interfaceLiteral(literal) -> {}
            case Tree.IndexExpression index when openNominal && LinkedOpenNominal.index(index)
                    || typeParameterMaps && LinkedTypeParameterMaps.sequenceIndex(index)
                    || mapItems && LinkedMapItems.sequenceIndex(index) -> {
                expression(index.getPrimary());
                expression(((Tree.Element) index.getElementOrRange()).getExpression());
            }
            case Tree.IndexExpression index when iterableViews && LinkedIterableViews.pairIndex(index)
                    || iterableMaterialization && LinkedIterableMaterialization.sortedIndex(index)
                    || iterableTables && LinkedIterableTables.sequenceIndex(index)
                    || internalMap && LinkedMapRuntime.index(index, typeParameterMaps, iterableTables)
                    || floatArray && LinkedFloatArray.index(index)
                    || sharedTuple && LinkedTuple.indexed(index)
                    || publicSingleton && LinkedSingleton.indexed(index, optionalSingleton)
                    || sharedEmpty && LinkedEmptySequence.indexed(index)
                    || sharedSingleton && LinkedEmptyOrSingleton.indexed(index) -> {
                expression(index.getPrimary());
                expression(((Tree.Element) index.getElementOrRange()).getExpression());
            }
            case Tree.SequenceEnumeration stream when iterableEnumerations && LinkedIterableCardinality.enumeration(stream) != null -> {
                var listing = LinkedIterableCardinality.enumeration(stream);
                listing.elements().forEach(this::expression);
                if (listing.tail() != null) expression(listing.tail());
            }
            case Tree.SequenceEnumeration stream when iterableNested && LinkedIterableNested.enumeration(stream) != null ->
                LinkedIterableNested.enumeration(stream).elements().forEach(this::expression);
            case Tree.SequenceEnumeration stream when iterableNested && LinkedIterableNested.empty(stream) -> {}
            case Tree.SequenceEnumeration stream when floatArray
                    && LinkedFloatArray.listed(stream.getSequencedArgument(), stream.getUnit()) != null ->
                LinkedFloatArray.listed(stream.getSequencedArgument(), stream.getUnit()).forEach(this::expression);
            case Tree.InOp membership when keyViews && LinkedKeyViews.face(membership.getRightTerm().getTypeModel(), membership.getUnit()) != null -> {
                expression(membership.getLeftTerm());
                expression(membership.getRightTerm());
            }
            case Tree.InOp membership when internalMap
                    && LinkedMapRuntime.face(membership.getRightTerm().getTypeModel(), membership.getUnit()) != null -> {
                expression(membership.getLeftTerm());
                expression(membership.getRightTerm());
            }
            case Tree.EqualityOp equality when entryTuple
                    && EntryTupleMetamodelProduct.entry(equality.getLeftTerm().getTypeModel(), term.getUnit())
                    && EntryTupleMetamodelProduct.entry(equality.getRightTerm().getTypeModel(), term.getUnit()) -> {
                expression(equality.getLeftTerm());
                expression(equality.getRightTerm());
            }
            case Tree.EntryOp entry when entryTuple && EntryTupleMetamodelProduct.entry(entry.getTypeModel(), entry.getUnit()) -> {
                expression(entry.getLeftTerm());
                expression(entry.getRightTerm());
            }
            case Tree.Tuple tuple when argumentSequences.selected(tuple) -> {
                if (tuple.getSequencedArgument() != null) for (var input : tuple.getSequencedArgument().getPositionalArguments()) {
                    if (variadicSequences && input instanceof Tree.SpreadArgument spread) expression(spread.getExpression());
                    else if (input instanceof Tree.ListedArgument listed) expression(listed.getExpression());
                    else reject(input, "Checked argument tuple requires listed elements and one trailing spread");
                }
            }
            case Tree.Tuple tuple when appliedClass && LinkedAppliedClass.characterTuple(tuple.getTypeModel(), tuple.getUnit()) -> {
                var values = LinkedAppliedClass.listed(tuple, LinkedAppliedClass.Invocation.POSITIONAL, tuple.getUnit());
                if (values == null) reject(tuple, "Registered Character tuples require listed Character values");
                values.forEach(this::expression);
            }
            case Tree.Tuple tuple when entryTuple && EntryTupleMetamodelProduct.pair(tuple.getTypeModel(), tuple.getUnit()) -> {
                for (var argument : tuple.getSequencedArgument().getPositionalArguments()) {
                    if (!(argument instanceof Tree.ListedArgument)) reject(argument, "Registered Tuple needs listed values");
                    expression(((Tree.ListedArgument) argument).getExpression());
                }
            }
            case Tree.Tuple tuple when sharedTuple && LinkedTuple.TUPLE.equals(LinkedTuple.carrier(tuple.getTypeModel())) -> {
                var args = tuple.getSequencedArgument().getPositionalArguments();
                if (args.size() != 1 || !(args.getFirst() instanceof Tree.ListedArgument))
                    reject(tuple, "Linked Tuple literals require one listed Integer and the canonical empty tail");
                expression(((Tree.ListedArgument) args.getFirst()).getExpression());
            }
            case Tree.Tuple tuple when sharedEmpty && LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(tuple.getTypeModel())) -> {}
            case Tree.AssignOp assignment when sharedIteration -> { expression(assignment.getLeftTerm()); expression(assignment.getRightTerm()); }
            case Tree.AddAssignOp assignment when iterableTables
                    && assignment.getLeftTerm().getTypeModel().isExactly(term.getUnit().getIntegerType())
                    && assignment.getRightTerm() instanceof Tree.DefaultOp fallback && groupedOptionalRead(fallback.getLeftTerm()) -> {
                expression(assignment.getLeftTerm());
                expression(assignment.getRightTerm());
            }
            case Tree.FunctionArgument lambda when linkedCallable(lambda.getTypeModel(), lambda)
                    || iterableLoopArgument && LinkedIterableLoops.callback(lambda.getTypeModel(), lambda.getUnit(),
                            lambda.getDeclarationModel().isDeclaredVoid()) != null -> {
                var list = lambda.getParameterLists().getFirst();
                for (var parameter : list.getParameters()) parameters.add(parameter.getParameterModel().getModel());
                var result = lambda.getUnit().getCallableReturnType(lambda.getTypeModel());
                var previousLoopArgument = iterableLoopArgument;
                var previousCollector = nestedCollectingBody;
                if (predicateStreams && LinkedIterablePredicates.callback(lambda.getTypeModel(), lambda.getUnit()) != null)
                    iterableLoopArgument = true;
                nestedCollectingBody = iterableNested && LinkedIterableNested.callback(lambda.getTypeModel(), lambda.getUnit()) != null;
                iterableLoopArgument |= nestedCollectingBody;
                try {
                    if (lambda.getExpression() != null) typedExpression(lambda.getExpression(), result);
                    else statements(lambda.getBlock(), result);
                } finally {
                    iterableLoopArgument = previousLoopArgument;
                    nestedCollectingBody = previousCollector;
                }
            }
            case Tree.BaseMemberExpression member -> {
                var declaration = member.getDeclaration();
                boolean collecting = iterableNested && LinkedIterableNested.callback(member.getTypeModel(), term.getUnit()) != null
                        && (LinkedIterableNested.localCollector(declaration) || iterableLoopArgument && members.containsKey(declaration));
                collecting |= iterableAccumulators && summaryArgument && members.containsKey(declaration)
                        && LinkedIterableAccumulators.callback(member.getTypeModel(), term.getUnit(), true) != null;
                collecting |= argumentSequences.selected(member) && members.containsKey(declaration);
                if (declaration instanceof Function && !(sharedCallable && parameters.contains(declaration)
                        && linkedCallable(member.getTypeModel(), term))
                        && !collecting)
                    reject(term, "Source library methods require direct calls");
                if (!collecting && !members.containsKey(declaration) && !parameters.contains(declaration) && !owners.containsKey(declaration)
                        && declaration != term.getUnit().getNullValueDeclaration()
                        && !(declarationContainers && LinkedDeclarationContainers.singleton(member))
                        && !(appliedInterface && LinkedAppliedInterface.emptyIterator(member))
                        && !(numericProtocols.number() && comparisonDeclaration(declaration))
                        && !(sharedEmpty && LinkedEmptySequence.singleton(declaration, term.getUnit()) != null) && !(sharedIteration
                        && List.of("finished", "true", "false").stream().anyMatch(name -> declaration == term.getUnit().getLanguageModuleDeclaration(name))))
                    reject(term, "Unsupported source-library reference");
            }
            case Tree.RangeOp range when formatHelpers && LinkedRuntimeIteration.characterRange(range.getTypeModel(), range.getUnit()) -> {
                expression(range.getLeftTerm());
                expression(range.getRightTerm());
            }
            case Tree.QualifiedMemberExpression member -> {
                if (variadicSequences && argumentSequences.sequenceValue(member.getPrimary())
                        && LinkedArgumentSequences.projectedProperty(member) != null) {
                    expression(member.getPrimary());
                    break;
                }
                if (publicRanges && (LinkedPublicRanges.keys(member) != null
                        || member.getDeclaration() instanceof Value && LinkedPublicRanges.member(member))) {
                    expression(member.getPrimary());
                    break;
                }
                if (iterableMaterialization && (LinkedIterableMaterialization.partitionProperty(member) != null
                        || LinkedIterableMaterialization.sortedProperty(member) != null)) {
                    expression(member.getPrimary());
                    break;
                }
                if (iterableTables && (LinkedIterableTables.property(member) != null
                        || LinkedIterableTables.sequenceProperty(member) != null)) {
                    expression(member.getPrimary());
                    break;
                }
                if (iterableNested && (LinkedIterableNested.property(member) != null || LinkedIterableNested.measure(member) != null)) {
                    expression(member.getPrimary());
                    break;
                }
                if (iterableViews && (LinkedIterableViews.property(member) != null || LinkedIterableViews.streamMeasure(member) != null)) {
                    expression(member.getPrimary());
                    break;
                }
                if (predicateStreams && LinkedIterablePredicates.sequenceProperty(member) != null) {
                    expression(member.getPrimary());
                    break;
                }
                if (nativeThrowables && (LinkedNativeThrowables.property(member) || LinkedNativeThrowables.suppressionProperty(member))) {
                    expression(member.getPrimary());
                    break;
                }
                if (iterableEnumerations && member.getDeclaration() instanceof Value && LinkedIterableCardinality.member(member, correspondenceCompanion) != null) {
                    expression(member.getPrimary());
                    break;
                }
                if ((openNominal && LinkedOpenNominal.member(member) != null
                        || typeParameterMaps && LinkedTypeParameterMaps.member(member) != null
                        || mapItems && LinkedMapItems.member(member) != null
                        || appliedInterface && LinkedAppliedInterface.member(member) != null
                        || appliedClass && LinkedAppliedClass.member(member) != null) && member.getDeclaration() instanceof Value) {
                    expression(member.getPrimary());
                    break;
                }
                if (declarationContainers && LinkedDeclarationContainers.member(member) != null
                        && member.getDeclaration() instanceof Value) {
                    expression(member.getPrimary());
                    break;
                }
                if (internalMap) {
                    var mapSlot = LinkedMapRuntime.slot(member, typeParameterMaps, iterableTables);
                    if (mapSlot == LinkedMapRuntime.Slot.KEYS) {
                        if (!keyViews) reject(member, "Checked Map and Correspondence keys require the unlinked Set-valued refinement");
                        expression(member.getPrimary());
                        break;
                    }
                    if (mapSlot == LinkedMapRuntime.Slot.SIZE || mapSlot == LinkedMapRuntime.Slot.EMPTY) {
                        expression(member.getPrimary());
                        break;
                    }
                }
                if (keyViews && LinkedKeyViews.member(member) != null) {
                    expression(member.getPrimary());
                    break;
                }
                if (entryTuple && (EntryTupleMetamodelProduct.entry(member.getPrimary().getTypeModel(), member.getUnit())
                        || typeParameterMaps && LinkedTypeParameterMaps.entry(member.getPrimary().getTypeModel(), member.getUnit()))) {
                    expression(member.getPrimary());
                    break;
                }
                if (slices.reversal(member)) {
                    expression(member.getPrimary());
                    break;
                }
                if (floatArray) {
                    var slot = LinkedFloatArray.slot(member);
                    if (slot == LinkedFloatArray.Slot.SIZE || slot == LinkedFloatArray.Slot.EMPTY || slot == LinkedFloatArray.Slot.REST) {
                        expression(member.getPrimary());
                        break;
                    }
                }
                var listSlot = LinkedFloatIndex.slot(member);
                if (floatIndexed && (listSlot == LinkedFloatIndex.Slot.SIZE || listSlot == LinkedFloatIndex.Slot.REST)) {
                    expression(member.getPrimary());
                    break;
                }
                if (formatHelpers && LinkedFormatText.reversed(member)) {
                    expression(member.getPrimary());
                    break;
                }
                if (stringBuilder && LinkedStringBuilder.slot(member) == LinkedStringBuilder.Slot.STRING) {
                    expression(member.getPrimary());
                    break;
                }
                if (floatParseResult && LinkedFloatParseResult.message(member)
                        || floatDirect && FloatDirectRuntimeProduct.target(member) instanceof Value) {
                    expression(member.getPrimary());
                    break;
                }
                if (member.getDeclaration() instanceof Function) reject(term, "Source library methods require direct calls");
                if (!members.containsKey(member.getDeclaration()) && numericProtocols.memberOwner(member.getDeclaration()) == null && !(sharedIteration
                        && member.getPrimary().getTypeModel().isExactly(member.getUnit().getIntegerType())
                        && member.getDeclaration() == member.getUnit().getIntegerDeclaration().getMember("string", null, false))
                        && !(sharedCharacter && LinkedCharacter.property(member))
                        && !linkedByteProperty(member)
                        && !(sharedEmpty && LinkedEmptySequence.slot(member) != null)
                        && !(sharedTuple && LinkedTuple.slot(member) != null)
                        && !(publicSingleton && LinkedSingleton.slot(member, optionalSingleton, numericSingletons) != null)
                        && !(sharedSingleton && LinkedEmptyOrSingleton.slot(member) != null))
                    reject(term, "Unsupported source-library member access");
                expression(member.getPrimary());
            }
            case Tree.InvocationExpression invocation -> {
                var primary = invocation.getPrimary();
                if (callableSequences) {
                    var slice = variadicSequences ? LinkedArgumentSequences.slice(invocation) : null;
                    if (slice != null) {
                        expression(((Tree.QualifiedMemberExpression) primary).getPrimary());
                        CheckedArguments.written(invocation, slice).values().forEach(this::expression);
                        break;
                    }
                    var selected = LinkedArgumentSequences.call(invocation, variadicSequences);
                    if (selected != null) {
                        if (LinkedArgumentSequences.signature(selected.function().getTypeModel(), invocation.getUnit(), variadicSequences) == null)
                            reject(invocation, "Fixed argument invocation requires a checked required Callable tuple");
                        expression(selected.function());
                        if (selected.arguments() != null) expression(selected.arguments());
                        break;
                    }
                    if (argumentSequences.callable(primary) && invocation.getPositionalArgumentList() != null
                            && LinkedArgumentSequences.signature(primary.getTypeModel(), invocation.getUnit(), variadicSequences) != null
                            && invocation.getPositionalArgumentList().getPositionalArguments().stream().allMatch(Tree.ListedArgument.class::isInstance)) {
                        expression(primary);
                        invocation.getPositionalArgumentList().getPositionalArguments().forEach(argument ->
                                expression(((Tree.ListedArgument) argument).getExpression()));
                        break;
                    }
                }
                if (publicRanges) {
                    var factory = LinkedPublicRanges.factory(invocation);
                    if (factory != null) {
                        CheckedArguments.written(invocation, factory.declaration()).values().forEach(this::expression);
                        break;
                    }
                    if (LinkedPublicRanges.indexes(invocation) != null) {
                        expression(((Tree.QualifiedMemberExpression) primary).getPrimary());
                        break;
                    }
                    if (primary instanceof Tree.QualifiedMemberExpression member && LinkedPublicRanges.member(member)
                            && member.getDeclaration() instanceof Function method) {
                        expression(member.getPrimary());
                        var supplied = CheckedArguments.written(invocation, method);
                        if (supplied == null) reject(invocation, "Checked range call requires listed or named arguments");
                        supplied.values().forEach(this::expression);
                        break;
                    }
                }
                var materialization = iterableMaterialization ? LinkedIterableMaterialization.call(invocation) : null;
                if (materialization != null) {
                    expression(materialization.member().getPrimary());
                    boolean previous = summaryArgument;
                    summaryArgument = materialization.binary();
                    try { expression(materialization.argument()); }
                    finally { summaryArgument = previous; }
                    break;
                }
                if (iterableTables) {
                    var table = LinkedIterableTables.call(invocation);
                    var mapping = LinkedIterableTables.mapping(invocation);
                    if (table != null || mapping != null) {
                        expression((table == null ? mapping.member() : table.member()).getPrimary());
                        boolean previous = summaryArgument;
                        summaryArgument = true;
                        try { (table == null ? mapping.supplied() : table.supplied()).values().forEach(this::expression); }
                        finally { summaryArgument = previous; }
                        break;
                    }
                }
                var accumulator = iterableAccumulators ? LinkedIterableAccumulators.call(invocation) : null;
                if (accumulator != null) {
                    if (accumulator.tupleMax()) reject(invocation, "The original native Tuple.max tail dispatch is not linked");
                    expression(accumulator.member().getPrimary());
                    boolean previous = summaryArgument;
                    summaryArgument = true;
                    try { accumulator.supplied().values().forEach(this::expression); }
                    finally { summaryArgument = previous; }
                    break;
                }
                if (iterableNested) {
                    var nested = LinkedIterableNested.call(invocation);
                    if (nested != null || LinkedIterableNested.expand(invocation)
                            || primary instanceof Tree.QualifiedMemberExpression member && LinkedIterableNested.contains(member)) {
                        var supplied = CheckedArguments.single(invocation);
                        if (supplied == null) reject(invocation, "Nested Iterable calls require one checked written argument");
                        if (primary instanceof Tree.QualifiedMemberExpression member) expression(member.getPrimary());
                        var previous = iterableLoopArgument;
                        if (nested != null && nested.operation() == IterableNestedProduct.Operation.FLAT_MAP) iterableLoopArgument = true;
                        try { expression(supplied); } finally { iterableLoopArgument = previous; }
                        break;
                    }
                }
                if (iterableViews) {
                    if (primary instanceof Tree.QualifiedMemberExpression slice && LinkedIterableViews.arraySlice(slice)) {
                        var length = CheckedArguments.single(invocation);
                        if (length == null) reject(invocation, "Checked Array slice requires the written Integer");
                        expression(slice.getPrimary());
                        expression(length);
                        break;
                    }
                    var view = LinkedIterableViews.call(invocation);
                    if (view != null) {
                        var arguments = CheckedArguments.written(invocation, (Function) view.member().getDeclaration());
                        if (arguments == null || arguments.isEmpty()) reject(invocation, "Checked Iterable view arguments require their written bindings");
                        expression(view.member().getPrimary());
                        arguments.values().forEach(this::expression);
                        break;
                    }
                    if (LinkedString.constructor(invocation)) {
                        var argument = unaryArgument(invocation, "Checked String construction requires one listed Character source");
                        var type = argument.getExpression().getTypeModel();
                        if (LinkedIterableViews.characterSource(type, term.getUnit()) || LinkedString.exact(type, term.getUnit())
                                || LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(type))
                                || LinkedString.SINGLETON.equals(LinkedString.carrier(type, term.getUnit()))) {
                            expression(argument.getExpression());
                            break;
                        }
                    }
                }
                var predicateStream = predicateStreams ? LinkedIterablePredicates.call(invocation) : null;
                if (predicateStream != null) {
                    var callback = CheckedArguments.single(invocation);
                    if (callback == null || !LinkedIterablePredicates.exactCallback(callback.getTypeModel(), predicateStream.element(), invocation.getUnit()))
                        reject(invocation, "Checked Iterable predicate streams require one exact Boolean(Element) callback");
                    expression(predicateStream.member().getPrimary());
                    var saved = iterableLoopArgument;
                    iterableLoopArgument = true;
                    try { expression(callback); }
                    finally { iterableLoopArgument = saved; }
                    break;
                }
                if (nativeThrowables && throwableInvocation(invocation, primary)) break;
                var search = searchableList ? LinkedSearchableList.call(invocation, searchableListRanges) : null;
                if (search != null) {
                    var written = search.arguments(invocation);
                    if (written == null) reject(invocation, "Checked inclusion requires an admitted pattern or element and index");
                    if (search.hasPattern() && !LinkedSearchableList.pattern(written.get(search.method().getFirstParameterList()
                            .getParameters().get(search.patternIndex())).getTypeModel(), invocation.getUnit()))
                        reject(invocation, "Checked inclusion requires a registered String, Array, or Empty pattern");
                    expression(search.member().getPrimary());
                    written.values().forEach(this::expression);
                    break;
                }
                var correspondence = correspondenceCompanion ? LinkedCorrespondenceCompanion.call(invocation) : null;
                if (correspondence != null) {
                    var keys = CheckedArguments.single(invocation);
                    if (keys == null || !LinkedCorrespondenceCompanion.emptyKeys(keys)
                            && !LinkedCorrespondenceCompanion.keys(keys.getTypeModel(), invocation.getUnit()))
                        reject(invocation, "Registered native Correspondence requires checked Integer keys");
                    expression(correspondence.member().getPrimary());
                    if (!LinkedCorrespondenceCompanion.emptyKeys(keys)) expression(keys);
                    break;
                }
                if (iterableCompanion && LinkedIterableCardinality.stringSlice(invocation) != null) {
                    var length = CheckedArguments.single(invocation);
                    if (length == null) reject(invocation, "Registered String traversal slice requires one checked Integer");
                    expression(((Tree.QualifiedMemberExpression) primary).getPrimary());
                    expression(length);
                    break;
                }
                if (iterableEnumerations && primary instanceof Tree.QualifiedMemberExpression access
                        && LinkedIterableCardinality.member(access, correspondenceCompanion) != null) {
                    expression(access.getPrimary());
                    expression(unaryArgument(invocation, "Checked cardinality requires one listed Integer").getExpression());
                    break;
                }
                if (iterableEnumerations && LinkedIterableCardinality.split(invocation)) {
                    var member = (Tree.QualifiedMemberExpression) primary;
                    expression(member.getPrimary());
                    var arguments = LinkedIterableCardinality.splitArguments(invocation);
                    if (arguments == null)
                        reject(invocation, "Registered String.split requires four fully supplied arguments");
                    var separator = ((Function) member.getDeclaration()).getFirstParameterList().getParameters().getFirst();
                    for (var argument : arguments.entrySet()) {
                        var saved = iterableLoopArgument;
                        iterableLoopArgument = argument.getKey() == separator;
                        try { expression(argument.getValue()); }
                        finally { iterableLoopArgument = saved; }
                    }
                    break;
                }
                if (iterableLoops && LinkedIterableLoops.call(invocation) != null) {
                    var member = (Tree.QualifiedMemberExpression) primary;
                    expression(member.getPrimary());
                    var saved = iterableLoopArgument;
                    iterableLoopArgument = true;
                    try { expression(unaryArgument(invocation, "Checked loop requires one listed callback").getExpression()); }
                    finally { iterableLoopArgument = saved; }
                    break;
                }
                var applied = appliedClass ? LinkedAppliedClass.call(invocation) : null;
                if (applied != null) {
                    expression(applied.receiver());
                    if (applied.invocation() == LinkedAppliedClass.Invocation.POSITIONAL) {
                        var packing = LinkedAppliedClass.positional(invocation);
                        if (packing == null)
                            reject(invocation, "Registered positional arguments require checked Character values, null, or Character sequences");
                        for (var item : packing.prefix()) {
                            var tuple = LinkedAppliedClass.listed(item, applied.invocation(), invocation.getUnit());
                            if (tuple == null) expression(item);
                            else tuple.forEach(this::expression);
                        }
                        if (packing.spread() != null) expression(packing.spread());
                    } else if (applied.argument() != null) {
                        var listed = LinkedAppliedClass.listed(applied.argument(), applied.invocation(), invocation.getUnit());
                        if (listed != null) listed.forEach(this::expression);
                        else expression(applied.argument());
                    }
                    break;
                }
                if (primary instanceof Tree.QualifiedMemberExpression access
                        && (appliedInterface && LinkedAppliedInterface.typeMethod(access)
                            || appliedClass && LinkedAppliedClass.typeMethod(access))) {
                    expression(access.getPrimary());
                    listedArguments(invocation, 1, "Checked Type operations require one listed operand")
                            .forEach(argument -> expression(argument.getExpression()));
                    break;
                }
                if (primary instanceof Tree.QualifiedMemberExpression access && access.getDeclaration() instanceof Function function
                        && (openNominal && LinkedOpenNominal.member(access) != null
                            || typeParameterMaps && LinkedTypeParameterMaps.member(access) != null
                            || mapItems && LinkedMapItems.member(access) != null
                            || appliedInterface && LinkedAppliedInterface.member(access) != null)) {
                    var written = CheckedArguments.written(invocation, function);
                    if (written == null || written.size() != function.getFirstParameterList().getParameters().size())
                        reject(invocation, "Registered declaration calls require their checked arguments");
                    expression(access.getPrimary());
                    written.values().forEach(this::expression);
                    break;
                }
                if (declarationContainers && primary instanceof Tree.QualifiedMemberExpression access
                        && LinkedDeclarationContainers.member(access) != null
                        && access.getDeclaration() instanceof Function function) {
                    var written = CheckedArguments.written(invocation, function);
                    if (written == null || written.size() != function.getFirstParameterList().getParameters().size())
                        reject(invocation, "Declaration-container calls require their checked arguments");
                    expression(access.getPrimary());
                    written.values().forEach(this::expression);
                    break;
                }
                var integerArray = summary ? LinkedSummary.arraySize(invocation, correspondenceCompanion, searchableList) : null;
                if (integerArray != null) {
                    var written = CheckedArguments.written(invocation, integerArray);
                    if (written == null || written.size() != 2)
                        reject(invocation, "Linked Integer Array construction requires size and element");
                    written.values().forEach(this::expression);
                    break;
                }
                if (keyViews && (LinkedKeyViews.factory(invocation) || LinkedKeyViews.publicIdentity(invocation))) {
                    var model = (Function) ((Tree.BaseMemberExpression) primary).getDeclaration();
                    var written = CheckedArguments.written(invocation, model);
                    if (written == null) reject(invocation, "Checked set and identity require listed or specified arguments");
                    var prior = summaryArgument;
                    summaryArgument = true;
                    try { written.values().forEach(this::expression); } finally { summaryArgument = prior; }
                    break;
                }
                if (keyViews && primary instanceof Tree.QualifiedMemberExpression access && LinkedKeyViews.member(access) != null) {
                    expression(access.getPrimary());
                    for (var input : listedArguments(invocation, LinkedKeyViews.member(access).arity,
                            "Checked key-view member requires its exact arguments")) expression(input.getExpression());
                    break;
                }
                if (summary && (LinkedSummary.map(invocation) || LinkedSummary.summarize(invocation))) {
                    var target = (Tree.StaticMemberOrTypeExpression) primary;
                    var written = CheckedArguments.written(invocation, (Function) target.getDeclaration());
                    if (written == null) reject(invocation, "Checked Summary and map require listed or specified arguments");
                    if (primary instanceof Tree.QualifiedMemberExpression member) expression(member.getPrimary());
                    boolean saved = summaryArgument;
                    summaryArgument = true;
                    try { written.values().forEach(this::expression); } finally { summaryArgument = saved; }
                    break;
                }
                if (internalMap && primary instanceof Tree.QualifiedMemberExpression access) {
                    var slot = LinkedMapRuntime.slot(access, typeParameterMaps, iterableTables);
                    if (slot != null && access.getDeclaration() instanceof Function) {
                        expression(access.getPrimary());
                        for (var arg : listedArguments(invocation, slot.arity, "Checked Map calls require listed arguments"))
                            expression(arg.getExpression());
                        break;
                    }
                }
                if (entryTuple && primary instanceof Tree.BaseTypeExpression constructor
                        && constructor.getDeclaration() == term.getUnit().getEntryDeclaration()
                        && EntryTupleMetamodelProduct.entry(invocation.getTypeModel(), term.getUnit())) {
                    for (var argument : listedArguments(invocation, 2, "Registered Entry requires two listed arguments"))
                        expression(argument.getExpression());
                    break;
                }
                if (numericProtocols.integer() && primary instanceof Tree.StaticMemberOrTypeExpression member
                        && IntegerFormatRuntimeProduct.target(member, term.getUnit()) != null) {
                    var positional = invocation.getPositionalArgumentList();
                    if (positional == null || positional.getPositionalArguments().isEmpty() || positional.getPositionalArguments().size() > 3)
                        reject(term, "Integer formatting requires one to three listed arguments");
                    for (var argument : listedArguments(invocation, positional.getPositionalArguments().size(),
                            "Integer formatting requires listed arguments")) expression(argument.getExpression());
                    break;
                }
                if (numericProtocols.integer() && IntegerCompleteRuntimeProduct.aggregate(primary) != null) {
                    var argument = unaryArgument(invocation, "Integer aggregation requires one listed input").getExpression();
                    expression(argument);
                    break;
                }
                if (floatArray && floatArrayCall(invocation)) break;
                if (LinkedStringBuilder.constructor(invocation)) {
                    if (!stringBuilder) reject(invocation, "StringBuilder requires the verified StringBuilder runtime");
                    listedArguments(invocation, 0, "Linked StringBuilder construction has no arguments");
                    break;
                }
                if (primary instanceof Tree.QualifiedMemberExpression access) {
                    var index = LinkedFloatIndex.slot(access);
                    if (index == LinkedFloatIndex.Slot.LIST_INDEX || index == LinkedFloatIndex.Slot.ITERABLE_INDEX) {
                        if (!floatIndexed) reject(invocation, "Float indexing requires the verified indexed collection runtime");
                        expression(access.getPrimary());
                        expression(unaryArgument(invocation, "Linked Float index requires one listed Integer").getExpression());
                        break;
                    }
                }
                if (formatHelpers && primary instanceof Tree.QualifiedMemberExpression member) {
                    if (LinkedFormatText.repeat(member)) {
                        expression(member.getPrimary());
                        expression(unaryArgument(invocation, "String.repeat requires one Integer").getExpression());
                        break;
                    }
                }
                if (formatHelpers && primary instanceof Tree.QualifiedMemberExpression member
                        && LinkedRuntimeIteration.iterator(member)
                        && hasLinkedIterableReceiver(member.getPrimary().getTypeModel(), member.getUnit())) {
                    expression(member.getPrimary());
                    listedArguments(invocation, 0, "Iterable iterator has no arguments");
                    break;
                }
                if (stringBuilder && primary instanceof Tree.QualifiedMemberExpression member) {
                    var slot = LinkedStringBuilder.slot(member);
                    if (slot != null && slot != LinkedStringBuilder.Slot.STRING) {
                        expression(member.getPrimary());
                        var args = listedArguments(invocation, slot == LinkedStringBuilder.Slot.ITERATOR ? 0 : 1,
                                "Unsupported linked StringBuilder arguments");
                        for (var arg : args) {
                            var input = arg.getExpression();
                            if (slot == LinkedStringBuilder.Slot.ANY
                                    && !LinkedStringBuilder.candidates(input.getTypeModel(), input.getUnit())
                                    && !(formatHelpers && LinkedRuntimeIteration.characterRange(input.getTypeModel(), input.getUnit())))
                                reject(input, "Linked StringBuilder.containsAny requires a public Character iterable or canonical Empty");
                            expression(input);
                        }
                        break;
                    }
                }
                if (floatParseResult && LinkedFloatParseResult.constructor(invocation)) {
                    expression(unaryArgument(invocation, "Linked ParseException requires one listed String argument").getExpression());
                    break;
                }
                if (floatDirect && FloatDirectRuntimeProduct.constructor(invocation)) {
                    if (completeFloat && invocation.getNamedArgumentList() != null)
                        floatArguments(invocation, FloatDirectRuntimeProduct.constructorParameters(term.getUnit()));
                    else expression(unaryArgument(invocation, "Linked Float construction requires one listed Float argument").getExpression());
                    break;
                }
                if (floatDirect && primary instanceof Tree.QualifiedMemberExpression member
                        && FloatDirectRuntimeProduct.target(member) instanceof Function method) {
                    expression(member.getPrimary());
                    if (completeFloat && invocation.getNamedArgumentList() != null)
                        floatArguments(invocation, method.getFirstParameterList().getParameters());
                    else expression(unaryArgument(invocation, "Linked Float methods require one listed argument").getExpression());
                    break;
                }
                var pair = FloatPairRuntimeProduct.target(invocation, completeFloat);
                if (pair != null) {
                    if (!floatPair) reject(invocation, "Float pair extrema require the verified Float pair runtime");
                    if (completeFloat && invocation.getNamedArgumentList() != null)
                        floatArguments(invocation, pair.getFirstParameterList().getParameters());
                    else
                        for (var argument : listedArguments(invocation, 2, "Linked Float pair extrema require two listed positional arguments"))
                            expression(argument.getExpression());
                    break;
                }
                var formatter = LinkedFloatFormat.target(invocation, completeFloat);
                if (formatter != null) {
                    if (!floatFormat) reject(invocation, "Float formatting requires the verified Float formatter runtime");
                    var written = CheckedArguments.written(invocation, formatter);
                    if (written == null) reject(invocation, "Linked Float formatting requires listed or specified arguments");
                    for (var argument : written.values()) expression(argument);
                    break;
                }
                if (LinkedFloatParseResult.parse(invocation, completeFloat) != null) {
                    if (!floatParse) reject(invocation, "Float parsing requires the verified Float parser runtime");
                    expression(floatUnaryArgument(invocation, "Linked Float parsing requires one listed or specified String input"));
                    break;
                }
                if (FloatExtremaRuntimeProduct.target(invocation, completeFloat) != null) {
                    if (!iterable.floatNonempty) reject(invocation, "Float stream extrema require the verified Float stream extrema runtime");
                    var argument = floatUnaryArgument(invocation, "Linked Float stream extrema require one listed or specified input");
                    if (FloatExtremaRuntimeProduct.absence(invocation) == null
                            || !FloatExtremaRuntimeProduct.input(argument.getTypeModel(), iterable, nativeFloatExtrema))
                        reject(argument, "Linked Float stream extrema require exact Float input and Absent=Null or Nothing");
                    expression(argument);
                    break;
                }
                if (LinkedFloatAggregates.target(invocation, completeFloat) != null) {
                    if (!floatAggregates) reject(invocation, "Float aggregation requires the verified Float aggregate runtime");
                    var argument = floatUnaryArgument(invocation, "Linked Float aggregation requires one listed or specified input");
                    if (!LinkedFloatAggregates.input(argument.getTypeModel(), iterable, nativeFloatAggregates))
                        reject(argument, LinkedFloatAggregates.admittedInputs(nativeFloatAggregates));
                    expression(argument);
                    break;
                }
                if (everyPair && LinkedPairs.call(invocation)) {
                    var args = listedArguments(invocation, 3, "Linked everyPair requires three listed positional arguments");
                    for (var argument : args.subList(0, 2)) {
                        var input = argument.getExpression();
                        if (!LinkedPairs.input(input.getTypeModel(), term.getUnit()))
                            reject(input, "Linked everyPair requires a checked Character iterable or canonical Empty");
                        expression(input);
                    }
                    var predicate = args.getLast().getExpression();
                    if (LinkedCallable.binarySignature(predicate.getTypeModel(), term.getUnit()) == null)
                        reject(predicate, "Linked everyPair requires an admitted fixed binary Boolean predicate");
                    expression(predicate);
                    break;
                }
                if (publicSingleton && primary instanceof Tree.QualifiedMemberExpression member && LinkedSingleton.map(member)) {
                    if (!singletonMap) reject(invocation, "Singleton.map requires the eager Singleton.map language runtime");
                    if (!LinkedSingleton.integerMap(invocation, member)) reject(invocation,
                            "Linked Singleton.map requires a Singleton<Integer> or Singleton<Integer?> receiver and Integer result");
                    expression(member.getPrimary());
                    var argument = unaryArgument(invocation, "Linked Singleton.map requires one listed callback argument");
                    var projection = argument.getExpression();
                    if (!linkedCallable(projection.getTypeModel(), projection))
                        reject(projection, "Linked Singleton.map requires a fixed Integer(Integer) or Integer(Integer?) callback");
                    typedExpression(projection, LinkedSingleton.projection(member));
                    break;
                }
                if (primary instanceof Tree.QualifiedMemberExpression member && LinkedArraySequenceSlices.spanSlot(member)) {
                    if (!slices.spansAvailable) reject(invocation, "Sequence spans require the selected span runtime");
                    if (!slices.spanCall(invocation))
                        reject(invocation, "Sequence spans require a guarded ArraySequence root or a proved view");
                    expression(member.getPrimary());
                    for (var argument : listedArguments(invocation, 2, "Linked Sequence spans and sublists require two listed Integer bounds"))
                        typedExpression(argument.getExpression(), term.getUnit().getIntegerType());
                    break;
                }
                if (primary instanceof Tree.QualifiedMemberExpression member && LinkedArraySequenceSlices.slot(member)) {
                    if (!slices.available) reject(invocation, "Sequence slicing requires the selected ArraySequence slice runtime");
                    if (!slices.call(invocation))
                        reject(invocation, "Sequence slicing requires an ArraySequence guard for the same source parameter");
                    expression(member.getPrimary());
                    int arity = member.getDeclaration().getName().equals("measure") ? 2 : 1;
                    for (var argument : listedArguments(invocation, arity, "Linked ArraySequence slices require listed Integer bounds"))
                        typedExpression(argument.getExpression(), term.getUnit().getIntegerType());
                    break;
                }
                if (primary instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() == iterable.collect) {
                    if (!iterable.collectDefault)
                        reject(invocation, "Iterable.collect requires the selected collect language runtime");
                    if (!iterable.inheritsCollectOnSelf(member))
                        reject(invocation, "Linked Iterable.collect requires self on a supplied Integer Iterable producer inheriting collect and map");
                    if (!iterable.nullableIntegerCollect(invocation, member))
                        reject(invocation, "Linked Iterable.collect requires the checked Integer? result");
                    var argument = unaryArgument(invocation, "Linked Iterable.collect requires one listed callback argument");
                    var projection = argument.getExpression();
                    if (!linkedCallable(projection.getTypeModel(), projection))
                        reject(projection, "Linked Iterable.collect requires a fixed unary Integer or Integer? callback");
                    typedExpression(projection, LinkedSingleton.projection(member));
                    break;
                }
                if (reifiedIterableMembers != null && primary instanceof Tree.StaticMemberOrTypeExpression member
                        && ReifiedIterableMembers.direct(member) && reifiedIterableMembers.resolve(member.getDeclaration()) != null) {
                    var receiver = iterableReceiver(iterable.receiverType(member));
                    if (!LinkedIterable.integerTransport(receiver))
                        reject(invocation, "Linked Iterable member requires a projected Integer receiver");
                    if (member instanceof Tree.QualifiedMemberExpression qualified) expression(qualified.getPrimary());
                    var target = member.getTarget();
                    var formals = ((Function) member.getDeclaration()).getFirstParameterList().getParameters();
                    var arguments = CheckedArguments.written(invocation, formals);
                    if (target == null || arguments == null || arguments.size() != formals.size())
                        reject(invocation, "Linked Iterable member requires explicit checked arguments");
                    for (var entry : arguments.entrySet())
                        typedExpression(entry.getValue(), target.getTypedParameter(entry.getKey()).getFullType());
                    break;
                }
                if (sharedCallable && !(primary instanceof Tree.StaticMemberOrTypeExpression reference
                        && reference.getDeclaration() instanceof Function function
                        && (members.containsKey(function) || numericProtocols.integer()
                        && numericProtocols.memberOwner(function) != null))
                        && linkedCallable(primary.getTypeModel(), term)) {
                    expression(primary);
                    var signature = callableSignature(primary.getTypeModel(), term.getUnit());
                    var binary = LinkedCallable.binary(signature);
                    var arguments = listedArguments(invocation, binary ? 2 : 1, binary
                            ? "Runtime binary predicate invocation requires two listed arguments"
                            : "Runtime callable invocation requires one listed Integer argument");
                    var expected = term.getUnit().getCallableArgumentTypes(primary.getTypeModel());
                    for (int i = 0; i < arguments.size(); i++) typedExpression(arguments.get(i).getExpression(), expected.get(i));
                    break;
                }
                if (invocation.getPrimary() instanceof Tree.BaseTypeExpression constructor) {
                    var owner = owners.get(constructor.getDeclaration());
                    if (publicSingleton && LinkedSingleton.constructor(invocation)) {
                        var carrier = LinkedSingleton.carrier(invocation.getTypeModel(), optionalSingleton, numericSingletons);
                        if (!LinkedSingleton.singleton(carrier) && LinkedSingleton.numericSingleton(carrier) == null)
                            reject(constructor, "Linked Singleton construction requires exact Singleton<Integer>"
                                    + (optionalSingleton ? " or Singleton<Integer?>" : "")
                                    + LinkedSingleton.numericApplications(numericSingletons));
                    } else if (sharedTuple && LinkedTuple.constructor(invocation)) {
                        if (!LinkedTuple.TUPLE.equals(LinkedTuple.carrier(invocation.getTypeModel())))
                            reject(constructor, "Linked Tuple construction requires exact Tuple<Integer,Integer,Empty>");
                    } else if (owner == null || owner.shape() != Shape.CLASS) {
                        reject(constructor, "Source library construction requires a supplied concrete class");
                    }
                } else if (invocation.getPrimary() instanceof Tree.BaseMemberExpression member
                        && member.getDeclaration() instanceof Function
                        && (members.containsKey(member.getDeclaration())
                            || numericProtocols.memberOwner(member.getDeclaration()) != null
                            || member.getDeclaration() == term.getUnit().getLanguageModuleDeclaration("print")
                            || sharedSingleton && LinkedEmptyOrSingleton.call(invocation))) {
                    // A supplied or linked instance method, or an admitted top-level call.
                } else if (invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member
                        && member.getDeclaration() instanceof Function && (members.containsKey(member.getDeclaration())
                                || numericProtocols.memberOwner(member.getDeclaration()) != null
                                || sharedIteration && member.getDeclaration() == iterator.next()
                                || iterableMap && iterable.slot(member, iterable.iterator)
                                        && iterableReceiver(member.getPrimary().getTypeModel()) != null
                                || sharedEmpty && LinkedEmptySequence.slot(member) != null
                                || sharedTuple && LinkedTuple.slot(member) != null
                                || publicSingleton && LinkedSingleton.slot(member, optionalSingleton, numericSingletons) != null
                                || sharedSingleton && LinkedEmptyOrSingleton.slot(member) != null)
                        && !member.getStaticMethodReference()) {
                    expression(member.getPrimary());
                } else reject(invocation.getPrimary(), "Source libraries support direct calls to supplied members and print");
                if (invocation.getNamedArgumentList() != null || invocation.getPositionalArgumentList() == null)
                    reject(term, "Source library calls require listed positional arguments");
                var target = ((Tree.MemberOrTypeExpression)invocation.getPrimary()).getTarget();
                for (var argument : invocation.getPositionalArgumentList().getPositionalArguments()) {
                    if (!(argument instanceof Tree.ListedArgument) || argument.getParameter() == null || target == null)
                        reject(argument, "Source library calls require checked listed positional arguments");
                    var supplied = ((Tree.ListedArgument)argument).getExpression();
                    expression(supplied);
                    requireJavaApplication(supplied.getTypeModel(), target.getTypedParameter(argument.getParameter()).getFullType(),
                            supplied, "Source library argument requires a Java-compatible applied type");
                }
            }
            default -> reject(term, "Unsupported source-library expression");
        }
    }

    private boolean floatArrayCall(Tree.InvocationExpression invocation) {
        var construction = LinkedFloatArray.constructor(invocation);
        if (construction != null) {
            var written = CheckedArguments.written(invocation, construction.formals());
            if (written == null) reject(invocation, "Linked Float Array construction requires listed or specified arguments");
            for (var site : written.values()) {
                var term = site.getTerm();
                var elements = !construction.sized() && term instanceof Tree.Tuple tuple
                        ? LinkedFloatArray.listed(tuple.getSequencedArgument(), tuple.getUnit()) : null;
                if (elements == null) expression(site);
                else elements.forEach(this::expression);
            }
            return true;
        }
        if (!(invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member)) return false;
        var slot = LinkedFloatArray.slot(member);
        if (slot != LinkedFloatArray.Slot.READ && slot != LinkedFloatArray.Slot.SET && slot != LinkedFloatArray.Slot.ITERATOR)
            return false;
        var written = CheckedArguments.written(invocation, (Function) member.getDeclaration());
        if (written == null) reject(invocation, "Linked Float Array calls require listed or specified arguments");
        expression(member.getPrimary());
        written.values().forEach(this::expression);
        return true;
    }

    private boolean linkedCallable(Type type, Node site) {
        var signature = callableSignature(type, site.getUnit());
        return sharedCallable && signature != null
                && (!(site instanceof Tree.Term term) || !LinkedArgumentSequences.registered(signature) || argumentSequences.selected(term));
    }

    private ScalarIr.Callable callableSignature(Type type, Unit unit) {
        if (iterableNested) {
            var collecting = LinkedIterableNested.callback(type, unit);
            if (collecting != null) return collecting;
        }
        if (predicateStreams) {
            var predicate = LinkedIterablePredicates.callback(type, unit);
            if (predicate != null) return predicate;
        }
        if (iterableAccumulators) {
            var comparator = LinkedIterableAccumulators.callback(type, unit, true);
            if (LinkedIterableAccumulators.callback(comparator)) return comparator;
        }
        if (nativeThrowables) {
            var writer = LinkedNativeThrowables.writer(type, unit);
            if (writer != null) return writer;
        }
        var legacy = LinkedCallable.signature(type, unit, singletonMap, everyPair, iterable.collectDefault);
        if (legacy != null) return legacy;
        var summarizing = summary ? LinkedSummary.callback(type, unit, true) : null;
        return summarizing != null || !callableSequences ? summarizing : LinkedArgumentSequences.signature(type, unit, variadicSequences);
    }

    private boolean linkedByteProperty(Tree.QualifiedMemberExpression member) {
        if (!numericSingletons.contains(LinkedSingleton.Numeric.BYTE)) return false;
        var bytes = LinkedSingleton.Numeric.BYTE.element(member.getUnit());
        return member.getPrimary().getTypeModel().isExactly(bytes)
                && member.getDeclaration().getContainer() == bytes.getDeclaration()
                && Set.of("signed", "unsigned").contains(member.getDeclaration().getName());
    }

    private ScalarIr.Reference iterableReceiver(Type type) {
        var carrier = iterable.carrier(type);
        if (carrier != null) return carrier;
        if (floatArray && LinkedFloatArray.exact(type, type.getDeclaration().getUnit())
                || floatIndexed && LinkedFloatIndex.receiver(type, type.getDeclaration().getUnit())) return LinkedIterable.FLOAT;
        return owners.containsKey(type.resolveAliases().getDeclaration()) ? iterable.sourceProducer(type) : null;
    }

    private boolean projectedStreamLocal(Type type) {
        if (iterable.carrier(type) != null) return true;
        var unit = type.getDeclaration().getUnit();
        if (iterableEnumerations && LinkedIterableCardinality.stream(type, unit, correspondenceCompanion) != null) return true;
        if (floatArray && LinkedFloatArray.exact(type, unit) || floatIndexed && LinkedFloatIndex.list(type, unit)) return true;
        if (hasLinkedIterableReceiver(type, unit)) return true;
        if (stringBuilder && LinkedStringBuilder.exact(type, unit)) return true;
        if (floatParseResult && (LinkedFloatParseResult.result(type, unit) || LinkedFloatParseResult.failure(type, unit)))
            return true;
        if (iterable.floatNonempty && type.isExactly(type.getDeclaration().getUnit().getOptionalType(
                type.getDeclaration().getUnit().getFloatType()))) return true;
        var cursor = iterator.application(type.resolveAliases());
        return cursor != null && (cursor.box().equals(LanguageRuntime.INTEGER)
                || iterable.floatSource && cursor.box().equals(LanguageRuntime.FLOAT));
    }

    private boolean hasLinkedIterableReceiver(Type type, Unit unit) {
        return formatHelpers && LinkedRuntimeIteration.characterRange(type, unit)
                && LinkedRuntimeIteration.element(type, unit) != null;
    }

    private Tree.ListedArgument unaryArgument(Tree.InvocationExpression invocation, String message) {
        return listedArguments(invocation, 1, message).getFirst();
    }

    private List<Tree.ListedArgument> listedArguments(Tree.InvocationExpression invocation, int arity, String message) {
        var listed = invocation.getPositionalArgumentList();
        if (invocation.getNamedArgumentList() != null || listed == null || listed.getPositionalArguments().size() != arity
                || listed.getPositionalArguments().stream().anyMatch(argument -> !(argument instanceof Tree.ListedArgument)))
            reject(invocation, message);
        return listed.getPositionalArguments().stream().map(Tree.ListedArgument.class::cast).toList();
    }

    Linkage link(Map<Declaration, ScalarIr.Reference> references, Map<Declaration, String> bindings) {
        var objects = new LinkedHashMap<ScalarIr.Reference, DeclarationShape>();
        var values = new LinkedHashMap<String, DeclarationShape>();
        var absence = new LinkedHashMap<ScalarIr.Reference, Boolean>();
        declarations.forEach((model, shape) -> {
            if (shape.shape() == Shape.VALUE) values.put(Objects.requireNonNull(bindings.get(model)), shape);
            else {
                var reference = Objects.requireNonNull(references.get(model));
                objects.put(reference, shape);
                if (sharedIteration && model instanceof ClassOrInterface owner && shape.shape() != Shape.INTERFACE) {
                    var view = owner.getType().getSupertype(owner.getUnit().getIterableDeclaration());
                    if (LinkedIterableLoops.receiver(view, owner.getUnit())) {
                        boolean optional = view.getTypeArgumentList().getLast().isNull();
                        if (optional || iterableLoops) absence.put(reference, optional);
                    }
                }
            }
        });
        var implementations = new LinkedHashMap<String, Member>();
        var slots = new LinkedHashMap<String, String>();
        members.forEach((model, member) -> {
            var binding = bindings.get(model);
            if (binding != null) implementations.put(binding, member);
            var slot = bindings.get(root(model));
            if (slot != null && member.callable()) slots.put(slot, member.javaName());
        });
        if (sharedIteration && bindings.containsKey(iterator.next())) slots.put(bindings.get(iterator.next()), "next");
        if (!numericProtocols.equals(LinkedNumericProtocols.NONE)) bindings.forEach((model, slot) -> {
            if (model instanceof TypedDeclaration member && numericProtocols.memberOwner(model) != null)
                slots.put(slot, LinkedNumericProtocols.javaName(member));
        });
        return new Linkage(Map.copyOf(objects), Map.copyOf(values), Map.copyOf(implementations), Map.copyOf(slots), sharedIteration, Map.copyOf(absence));
    }

    private static Declaration root(Declaration declaration) {
        while (declaration.getRefinedDeclaration() != declaration)
            declaration = declaration.getRefinedDeclaration();
        return declaration;
    }
    static String applied(String type, List<String> arguments) {
        return arguments.isEmpty() ? type : type + "<" + String.join(",", arguments) + ">";
    }
    private boolean throwableInvocation(Tree.InvocationExpression call, Tree.Term primary) {
        if (LinkedNativeThrowables.trace(call)) {
            var model = (Function) ((Tree.BaseMemberExpression) primary).getDeclaration();
            var supplied = CheckedArguments.written(call, model);
            if (supplied == null || !supplied.containsKey(model.getFirstParameterList().getParameters().getFirst()))
                reject(call, "Checked printStackTrace requires Throwable and an optional unary String writer");
            var saved = iterableLoopArgument;
            iterableLoopArgument = true;
            try { supplied.values().forEach(this::expression); }
            finally { iterableLoopArgument = saved; }
            return true;
        }
        if (primary instanceof Tree.BaseTypeExpression constructor
                && constructor.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class type
                && LinkedNativeThrowables.concrete(type, call.getUnit()) != null) {
            var supplied = CheckedArguments.written(call, type.getParameterList().getParameters());
            if (supplied == null) reject(call, "Checked throwable constructor requires listed or specified arguments");
            supplied.values().forEach(this::expression);
            return true;
        }
        if (primary instanceof Tree.QualifiedMemberExpression member
                && (LinkedNativeThrowables.member(member, "printStackTrace") || LinkedNativeThrowables.member(member, "addSuppressed"))) {
            expression(member.getPrimary());
            var method = (Function) member.getDeclaration();
            var supplied = CheckedArguments.written(call, method);
            if (supplied == null) reject(call, "Checked Throwable member requires its declared arguments");
            supplied.values().forEach(this::expression);
            return true;
        }
        return false;
    }

    private boolean inclusionIndex(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        if (term instanceof Tree.BaseMemberExpression read) return inclusionResults.contains(read.getDeclaration());
        if (!(term instanceof Tree.InvocationExpression invocation)) return false;
        var search = LinkedSearchableList.call(invocation, true);
        return search != null && search.indexResult();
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
