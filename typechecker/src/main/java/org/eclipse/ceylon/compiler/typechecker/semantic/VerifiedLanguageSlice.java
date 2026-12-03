package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.*;
import java.lang.annotation.ElementType;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.Supplier;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked declaration identities for the pinned JVM language-library build. */
public final class VerifiedLanguageSlice {
    private static final String PACKAGE = "ceylon/language/";
    static final String CLASS_NAME = LanguageBootstrap.ROOT + PACKAGE + "className.ceylon";
    static final String CLASS_NAME_SHA256 = "5ac64b9a67915aa223872241448e383a3c581d257992b9498cae0e3dab29a118";
    private static final String ANNOTATIONS = LanguageBootstrap.ROOT + PACKAGE + "annotations.ceylon";
    public static final String STRING_SOURCE = LanguageBootstrap.ROOT + PACKAGE + "String.ceylon";
    public static final String STRING_SHA256 = "4c695cf6a306b228a6bbebe6d29e2bf7eade61f80278aad6ecb2fa7eafa44208";
    public static final String ANYTHING_SOURCE = LanguageBootstrap.ROOT + PACKAGE + "Anything.ceylon";
    public static final String ANYTHING_SHA256 = "5e4bb8de30adf3bebfa85c66208311e4f0c3d3e38b9cd5b9e0eb6e671f91efdb";
    public static final VerifiedLanguageFunction.Descriptor EVERY_PAIR = VerifiedLanguageFunction.DESCRIPTORS.stream()
            .filter(descriptor -> descriptor.name().equals("everyPair")).findFirst().orElseThrow();
    public static final List<VerifiedSequences.Pin> BOOLEAN_SOURCES = List.of(
            new VerifiedSequences.Pin("Boolean", 1425, "6c563f8f649501ce4e093bc6beb4d08c2cbc8c002df21e01bdcc3c086b0d4d7c"),
            new VerifiedSequences.Pin("ParseException", 719, "2d9bd921e2041f865d1b7da510ac10e0ac7f1a8128d43d0a5ec83b1982a385bf"),
            new VerifiedSequences.Pin("Exception", 1439, "ed4a859dc3e4737cc3ccead06928ca7f385ebbbe2747b5378a27f0fb817c4ad1"));
    public static final String CALLABLE = LanguageBootstrap.ROOT + PACKAGE + "Callable.ceylon";
    public static final String CALLABLE_SHA256 = "fcd655d09666490794a01474d0eb272bfb7362b27a236427598ec2acd8118b2e";
    private static final Map<String, String> PINS = Map.of(
            VerifiedFinishedUnit.SOURCE, VerifiedFinishedUnit.SHA256,
            CLASS_NAME, CLASS_NAME_SHA256,
            ANNOTATIONS, "9fe762ebf1535f7bb983b7ab44b94e0a5f7aa929c21c0d93d66370477f41ebe3");
    private static final Map<String, String> EXTREMA_PINS = VerifiedLanguageFunction.RESOURCES.stream()
            .filter(resource -> List.of("smallest", "largest").contains(resource.file()))
            .collect(java.util.stream.Collectors.toUnmodifiableMap(
                    VerifiedLanguageFunction.Resource::source, VerifiedLanguageFunction.Resource::sha256));

    public record AnnotationProjection(String owner, Set<ElementType> targets, Optional<String> stringSequence) {
        public AnnotationProjection { targets = Set.copyOf(targets); }
    }

    private final VerifiedFinishedUnit finished;
    private final VerifiedComparisonUnit comparison;
    private final VerifiedComparableUnit comparable;
    private final List<VerifiedLanguageFunction> extrema;
    private final VerifiedLanguageFunction everyPair;
    private final List<AnnotationProjection> annotations;
    private final String nativeName;
    private final String stringDeclaration;
    private final List<VerifiedJvmLeaves.Body> jvmLeaves;
    private final List<VerifiedJvmLeaves.Publication> publishedJvmDeclarations;
    private final VerifiedStreamUnit iterator;
    private final VerifiedStreamUnit iterable;
    private final CheckedUnit iterationParent;
    private final List<CheckedUnit> callableContracts;
    private final List<CheckedUnit> booleanUnits;
    private final CheckedUnit nativeBases;
    private final List<VerifiedRuntimeObjects> runtimeObjects;
    private final VerifiedNativeNumbers nativeNumbers;
    private final List<VerifiedNumericUnit> numericProtocols;
    private final VerifiedInitializationError initializationError;
    private final VerifiedNominalRuntime nominalRuntime;
    private final VerifiedCharacterRuntime characterRuntime;
    private final VerifiedSequences emptySequenceRuntime;
    private final VerifiedSequences.Owner emptyIterator;
    private final VerifiedEmptyOrSingleton emptyOrSingleton;
    private final VerifiedNullRuntime nullRuntime;
    private final VerifiedFloatParser floatParser;
    private final VerifiedStringBuilder stringBuilder;
    private final VerifiedFormatHelpers formatHelpers;
    private final VerifiedSpan span;
    private final VerifiedArray array;

    public VerifiedFloatParser floatParser() { return floatParser; }
    public VerifiedStringBuilder stringBuilder() { return stringBuilder; }
    public VerifiedFormatHelpers formatHelpers() { return formatHelpers; }
    public VerifiedSpan span() { return span; }
    public VerifiedArray array() { return array; }

    private VerifiedLanguageSlice(VerifiedFinishedUnit finished, VerifiedComparisonUnit comparison, VerifiedComparableUnit comparable,
            List<VerifiedLanguageFunction> extrema, VerifiedLanguageFunction everyPair, List<AnnotationProjection> annotations, String nativeName,
            List<VerifiedJvmLeaves.Body> jvmLeaves, List<VerifiedJvmLeaves.Publication> publishedJvmDeclarations,
            List<VerifiedStreamUnit> streams, List<VerifiedRuntimeObjects> runtimeObjects, CheckedUnit iterationParent,
            List<CheckedUnit> callableContracts, List<CheckedUnit> booleanUnits, CheckedUnit nativeBases,
            VerifiedNativeNumbers nativeNumbers, List<VerifiedNumericUnit> numericProtocols, VerifiedInitializationError initializationError,
            VerifiedNominalRuntime nominalRuntime, VerifiedCharacterRuntime characterRuntime,
            VerifiedSequences emptySequenceRuntime, VerifiedSequences.Owner emptyIterator,
            VerifiedEmptyOrSingleton emptyOrSingleton, VerifiedNullRuntime nullRuntime, VerifiedFloatParser floatParser,
            VerifiedStringBuilder stringBuilder, VerifiedFormatHelpers formatHelpers, VerifiedSpan span, VerifiedArray array,
            String stringDeclaration) {
        this.finished = finished;
        this.comparison = comparison;
        this.comparable = comparable;
        this.extrema = List.copyOf(extrema);
        this.everyPair = everyPair;
        this.annotations = List.copyOf(annotations);
        this.nativeName = nativeName;
        this.stringDeclaration = stringDeclaration;
        this.jvmLeaves = List.copyOf(jvmLeaves);
        this.publishedJvmDeclarations = List.copyOf(publishedJvmDeclarations);
        this.iterator = streams.getFirst();
        this.iterable = streams.getLast();
        this.iterationParent = iterationParent;
        this.callableContracts = List.copyOf(callableContracts);
        this.booleanUnits = List.copyOf(booleanUnits);
        this.nativeBases = nativeBases;
        this.runtimeObjects = List.copyOf(runtimeObjects);
        this.nativeNumbers = nativeNumbers;
        this.numericProtocols = List.copyOf(numericProtocols);
        this.initializationError = initializationError;
        this.nominalRuntime = nominalRuntime;
        this.characterRuntime = characterRuntime;
        this.emptySequenceRuntime = emptySequenceRuntime;
        this.emptyIterator = emptyIterator;
        this.emptyOrSingleton = emptyOrSingleton;
        this.nullRuntime = nullRuntime;
        this.floatParser = floatParser;
        this.stringBuilder = stringBuilder;
        this.formatHelpers = formatHelpers;
        this.span = span;
        this.array = array;
    }

    // Other bootstrap callers retain their existing source selection and admission rules.
    public static VerifiedLanguageSlice check() {
        return check(name -> VerifiedLanguageSlice.class.getClassLoader().getResourceAsStream(name));
    }

    public static VerifiedLanguageSlice checkForPublication() {
        var protocols = VerifiedNumericUnit.RESOURCES.stream().map(VerifiedNumericUnit.Resource::source)
                .collect(java.util.stream.Collectors.toCollection(java.util.HashSet::new));
        protocols.add(CALLABLE);
        BOOLEAN_SOURCES.forEach(pin -> protocols.add(pin.source()));
        return check(name -> VerifiedLanguageSlice.class.getClassLoader().getResourceAsStream(name),
                false, true, false, false, false, false, protocols, LanguageBootstrap::loadForPublication);
    }

    /** Checks the usual bundle with the supplied, byte-pinned Comparison source stream. */
    public static VerifiedLanguageSlice checkWithComparison(Supplier<InputStream> comparison) {
        return check(name -> name.equals(VerifiedComparisonUnit.SOURCE) ? comparison.get()
                : VerifiedLanguageSlice.class.getClassLoader().getResourceAsStream(name));
    }

    public static boolean orderingSource(String name) {
        return name.equals(VerifiedComparisonUnit.SOURCE) || name.equals(VerifiedComparableUnit.SOURCE)
                || EXTREMA_PINS.containsKey(name);
    }

    /** Checks the pinned ordering sources in the same bootstrap model. */
    public static VerifiedLanguageSlice checkWithOrdering(java.util.function.Function<String, InputStream> sources) {
        return check(name -> orderingSource(name) ? sources.apply(name)
                : VerifiedLanguageSlice.class.getClassLoader().getResourceAsStream(name));
    }

    /** Selects the JVM bodies only for the byte-pinned platform leaves. */
    public static VerifiedLanguageSlice checkWithJvmLeaves(java.util.function.Function<String, InputStream> sources) {
        return checkWithJvmLeaves(sources, false);
    }

    public static VerifiedLanguageSlice checkWithJvmLeaves(java.util.function.Function<String, InputStream> sources,
            boolean iterator) {
        return checkWithRuntimeSelection(sources, iterator, false, false);
    }

    public static VerifiedLanguageSlice checkWithRuntimeObjects(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, false);
    }

    public static VerifiedLanguageSlice checkWithNominalRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true);
    }

    public static VerifiedLanguageSlice checkWithCharacterRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true, true, false);
    }

    public static VerifiedLanguageSlice checkWithEmptySequenceRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true, true, true);
    }

    private static final Set<String> EMPTY_SEQUENCE_SOURCES = Set.of("List", "Sequential", "Empty");

    public static boolean emptySequenceSource(String name) {
        return name.equals(CALLABLE) || VerifiedSequences.PINS.stream()
                .anyMatch(pin -> EMPTY_SEQUENCE_SOURCES.contains(pin.name()) && pin.source().equals(name));
    }

    public static VerifiedLanguageSlice checkWithTupleRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true, true, true, true);
    }

    public static VerifiedLanguageSlice checkWithEmptyOrSingletonRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true, true, true, true, true);
    }

    public static VerifiedLanguageSlice checkWithSingletonRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true, true, true, true, true, true);
    }

    public static VerifiedLanguageSlice checkWithOptionalSingletonRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true, true, true, true, true, true, true);
    }

    public static VerifiedLanguageSlice checkWithIterableMapRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true, true, true, true, true, true, true,
                VerifiedStreamUnit.ITERABLE.source());
    }

    public static VerifiedLanguageSlice checkWithStringRuntime(java.util.function.Function<String, InputStream> sources) {
        return checkWithRuntimeSelection(sources, true, true, true, true, true, true, true, true, true,
                VerifiedStreamUnit.ITERABLE.source(), STRING_SOURCE);
    }

    public static VerifiedLanguageSlice checkWithEveryPairRuntime(java.util.function.Function<String, InputStream> sources,
            String... additionalSources) {
        return checkWithEveryPairRuntime(sources, false, additionalSources);
    }

    public static VerifiedLanguageSlice checkWithEveryPairRuntime(java.util.function.Function<String, InputStream> sources,
            boolean formatHelpers, String... additionalSources) {
        var selected = new java.util.LinkedHashSet<>(List.of(VerifiedStreamUnit.ITERABLE.source(), STRING_SOURCE,
                ANYTHING_SOURCE, EVERY_PAIR.source()));
        selected.addAll(List.of(additionalSources));
        if (formatHelpers) selected.add(VerifiedFormatHelpers.SOURCE);
        return checkWithRuntimeSelection(sources, true, true, true, true, true, true, true, true, true,
                formatHelpers, selected.toArray(String[]::new));
    }

    public static final VerifiedSequences.Pin SINGLETON_SOURCE = VerifiedSequences.PINS.stream()
            .filter(pin -> pin.name().equals("Singleton")).findFirst().orElseThrow();

    private static final Set<String> TUPLE_SOURCES = Set.of("Sequence", "Tuple");

    public static boolean tupleRuntimeSource(String name) {
        return VerifiedSequences.PINS.stream()
                .anyMatch(pin -> TUPLE_SOURCES.contains(pin.name()) && pin.source().equals(name));
    }

    public static Map<String, String> tupleRuntimeSourceDigests() {
        var sources = new TreeMap<String, String>();
        for (var pin : VerifiedSequences.PINS)
            if (TUPLE_SOURCES.contains(pin.name()))
                sources.put("language/src/" + PACKAGE + pin.name() + ".ceylon", pin.sha256());
        return sources;
    }

    public static Map<String, String> emptySequenceSourceDigests() {
        var sources = new TreeMap<String, String>();
        sources.put("language/src/" + PACKAGE + "Callable.ceylon", CALLABLE_SHA256);
        for (var pin : VerifiedSequences.PINS)
            if (EMPTY_SEQUENCE_SOURCES.contains(pin.name()))
                sources.put("language/src/" + PACKAGE + pin.name() + ".ceylon", pin.sha256());
        return sources;
    }

    private static VerifiedLanguageSlice checkWithRuntimeSelection(java.util.function.Function<String, InputStream> sources,
            boolean iterator, boolean runtimeObjects, boolean nominalRuntime) {
        return checkWithRuntimeSelection(sources, iterator, runtimeObjects, nominalRuntime, false, false);
    }

    private static VerifiedLanguageSlice checkWithRuntimeSelection(java.util.function.Function<String, InputStream> sources,
            boolean iterator, boolean runtimeObjects, boolean nominalRuntime, boolean characterRuntime, boolean emptySequence) {
        return checkWithRuntimeSelection(sources, iterator, runtimeObjects, nominalRuntime, characterRuntime, emptySequence, false);
    }

    private static VerifiedLanguageSlice checkWithRuntimeSelection(java.util.function.Function<String, InputStream> sources,
            boolean iterator, boolean runtimeObjects, boolean nominalRuntime, boolean characterRuntime, boolean emptySequence,
            boolean tupleRuntime) {
        return checkWithRuntimeSelection(sources, iterator, runtimeObjects, nominalRuntime, characterRuntime,
                emptySequence, tupleRuntime, false);
    }

    private static VerifiedLanguageSlice checkWithRuntimeSelection(java.util.function.Function<String, InputStream> sources,
            boolean iterator, boolean runtimeObjects, boolean nominalRuntime, boolean characterRuntime, boolean emptySequence,
            boolean tupleRuntime, boolean emptyOrSingleton) {
        return checkWithRuntimeSelection(sources, iterator, runtimeObjects, nominalRuntime, characterRuntime,
                emptySequence, tupleRuntime, emptyOrSingleton, false);
    }

    private static VerifiedLanguageSlice checkWithRuntimeSelection(java.util.function.Function<String, InputStream> sources,
            boolean iterator, boolean runtimeObjects, boolean nominalRuntime, boolean characterRuntime, boolean emptySequence,
            boolean tupleRuntime, boolean emptyOrSingleton, boolean singleton) {
        return checkWithRuntimeSelection(sources, iterator, runtimeObjects, nominalRuntime, characterRuntime, emptySequence,
                tupleRuntime, emptyOrSingleton, singleton, false);
    }

    private static VerifiedLanguageSlice checkWithRuntimeSelection(java.util.function.Function<String, InputStream> sources,
            boolean iterator, boolean runtimeObjects, boolean nominalRuntime, boolean characterRuntime, boolean emptySequence,
            boolean tupleRuntime, boolean emptyOrSingleton, boolean singleton, boolean optionalSingleton, String... additionalSources) {
        return checkWithRuntimeSelection(sources, iterator, runtimeObjects, nominalRuntime, characterRuntime, emptySequence,
                tupleRuntime, emptyOrSingleton, singleton, optionalSingleton, false, additionalSources);
    }

    private static VerifiedLanguageSlice checkWithRuntimeSelection(java.util.function.Function<String, InputStream> sources,
            boolean iterator, boolean runtimeObjects, boolean nominalRuntime, boolean characterRuntime, boolean emptySequence,
            boolean tupleRuntime, boolean emptyOrSingleton, boolean singleton, boolean optionalSingleton, boolean formatHelpers,
            String... additionalSources) {
        var selected = Set.of(additionalSources);
        return check(name -> orderingSource(name) || VerifiedJvmLeaves.selection(name).isPresent()
                || selected.contains(name)
                || iterator && name.equals(VerifiedStreamUnit.RESOURCES.getFirst().source())
                || runtimeObjects && VerifiedRuntimeObjects.selection(name).isPresent()
                || characterRuntime && VerifiedCharacterRuntime.selects(name)
                || emptySequence && emptySequenceSource(name)
                || tupleRuntime && tupleRuntimeSource(name)
                || emptyOrSingleton && name.equals(VerifiedEmptyOrSingleton.SOURCE)
                || singleton && name.equals(SINGLETON_SOURCE.source())
                || optionalSingleton && name.equals(VerifiedNullRuntime.SOURCE)
                || nominalRuntime && (VerifiedNominalRuntime.selects(name) || name.equals(ANNOTATIONS)) ? sources.apply(name)
                : VerifiedLanguageSlice.class.getClassLoader().getResourceAsStream(name), true, runtimeObjects,
                nominalRuntime, characterRuntime, emptySequence, emptyOrSingleton, optionalSingleton, formatHelpers, selected);
    }

    static VerifiedLanguageSlice check(LanguageBootstrap.Resources resources) {
        return check(resources, false, false, false, false, false, false, false, false, Set.of());
    }

    private static VerifiedLanguageSlice check(LanguageBootstrap.Resources resources, boolean checkJvmLeaves,
            boolean runtimeObjects, boolean nominalRuntime, boolean characterRuntime, boolean emptySequence,
            boolean emptyOrSingleton, boolean optionalSingleton, boolean formatHelpers, Set<String> selected) {
        return check(resources, nominalRuntime, characterRuntime, emptySequence, emptyOrSingleton, optionalSingleton,
                formatHelpers, selected, sources -> LanguageBootstrap.load(sources, checkJvmLeaves, runtimeObjects,
                        nominalRuntime, selected.contains(VerifiedFloatParser.SOURCE),
                        selected.contains(VerifiedStringBuilder.SOURCE), formatHelpers, PlatformJavaMembers::resolveRequests));
    }

    private static VerifiedLanguageSlice check(LanguageBootstrap.Resources resources, boolean nominalRuntime,
            boolean characterRuntime, boolean emptySequence, boolean emptyOrSingleton, boolean optionalSingleton,
            boolean formatHelpers, Set<String> selected,
            java.util.function.Function<LanguageBootstrap.Resources, LanguageBootstrap.Model> load) {
        try {
            return TypeCache.doWithoutCaching(() -> verify(resources, nominalRuntime, characterRuntime,
                    emptySequence, emptyOrSingleton, optionalSingleton, formatHelpers, selected, load));
        } finally {
            Type.resetDepth(0);
        }
    }

    private static VerifiedLanguageSlice verify(LanguageBootstrap.Resources resources, boolean nominalRuntime,
            boolean characterRuntime, boolean emptySequence, boolean emptyOrSingleton, boolean optionalSingleton,
            boolean formatHelpers, Set<String> selected,
            java.util.function.Function<LanguageBootstrap.Resources, LanguageBootstrap.Model> load) {
        var language = load.apply(name -> {
            var characterSource = characterRuntime ? VerifiedCharacterRuntime.source(name) : null;
            var pin = name.equals(ANNOTATIONS) ? PINS.get(name)
                    : name.equals(STRING_SOURCE) && selected.contains(name) ? STRING_SHA256
                    : name.equals(ANYTHING_SOURCE) && selected.contains(name) ? ANYTHING_SHA256
                    : name.equals(VerifiedFloatParser.SOURCE) && selected.contains(name) ? VerifiedFloatParser.SHA256
                    : emptySequence && name.equals(CALLABLE) ? CALLABLE_SHA256
                    : optionalSingleton && name.equals(VerifiedNullRuntime.SOURCE) ? VerifiedNullRuntime.SHA256
                    : emptyOrSingleton && name.equals(VerifiedEmptyOrSingleton.SOURCE) ? VerifiedEmptyOrSingleton.SHA256 : null;
            if (formatHelpers && name.equals(VerifiedFormatHelpers.SOURCE)) pin = VerifiedFormatHelpers.SHA256;
            if (selected.contains(VerifiedStringBuilder.SOURCE) && VerifiedStringBuilder.PINS.containsKey(name))
                pin = VerifiedStringBuilder.PINS.get(name);
            if (pin == null && characterSource == null) return resources.open(name);
            try (var input = resources.open(name)) {
                if (input == null) throw new FileNotFoundException((characterSource == null
                        ? "Missing library source " : "Missing bootstrap resource ") + name);
                var bytes = input.readAllBytes();
                var digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
                if (characterSource == null && !digest.equals(pin))
                    throw new IOException("Pinned library source mismatch: " + name);
                if (characterSource != null && (bytes.length != characterSource.bytes || !digest.equals(characterSource.digest())))
                    throw new IOException("Pinned bootstrap resource mismatch: " + name);
                return new ByteArrayInputStream(bytes);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        });
        var annotations = declarations(language.units(), ANNOTATIONS);
        var extrema = language.executable().stream()
                .filter(function -> EXTREMA_PINS.containsKey(function.unit().sourceName())).toList();
        var projections = new ArrayList<>(List.of(project(annotations, "SharedAnnotation", null), project(annotations, "NativeAnnotation", "backends")));
        if (nominalRuntime) {
            projections.add(project(annotations, "AbstractAnnotation", null));
            projections.add(project(annotations, "StaticAnnotation", null));
        }
        if (characterRuntime) projections.add(project(annotations, "FinalAnnotation", null));
        if (selected.contains(VerifiedNativeNumbers.BYTE.source())) projections.add(project(annotations, "AliasesAnnotation", "aliases"));
        if (emptySequence) verifyCallable(language.units());
        if (selected.contains(BOOLEAN_SOURCES.getFirst().source())) {
            projections.add(project(annotations, "StaticAnnotation", null));
            projections.add(project(annotations, "AbstractAnnotation", null));
        }
        var everyPair = selected.contains(EVERY_PAIR.source()) ? language.executable().stream()
                .filter(function -> function.declaration().getName().equals(EVERY_PAIR.name())).findFirst().orElseThrow() : null;
        return new VerifiedLanguageSlice(language.finished(), language.comparison(), language.comparable(), extrema, everyPair, projections,
                language.classNameHeader().getName(), language.jvmLeaves(), language.publishedJvmDeclarations(),
                language.streams(), language.runtimeObjects(), language.units().stream().filter(unit ->
                    unit.compilationUnit().getUnit() == language.streams().getLast().declaration().getSatisfiedTypes().getFirst()
                            .getDeclaration().getUnit()).findFirst().orElseThrow(),
                selected.contains(CALLABLE) ? callableContracts(language.units()) : List.of(),
                language.units().stream().filter(unit -> selected.contains(unit.sourceName())
                        && BOOLEAN_SOURCES.stream().anyMatch(pin -> pin.source().equals(unit.sourceName()))).toList(),
                language.units().stream().filter(unit -> unit.sourceName().equals(VerifiedNominalRuntime.Source.BASES.path()))
                        .findFirst().orElse(null),
                language.nativeNumbers(), language.numeric().stream().filter(protocol -> selected.contains(protocol.unit().sourceName())).toList(),
                language.initializationError(), nominalRuntime ? VerifiedNominalRuntime.verify(language.units()) : null,
                characterRuntime ? VerifiedCharacterRuntime.verify(language.units()) : null,
                emptySequence ? language.sequences() : null,
                 language.sequences().emptyIterator(),
                emptyOrSingleton ? VerifiedEmptyOrSingleton.verify(declarations(language.units(), VerifiedEmptyOrSingleton.SOURCE)) : null,
                optionalSingleton ? VerifiedNullRuntime.verify(declarations(language.units(), VerifiedNullRuntime.SOURCE)) : null,
                language.floatParser(), language.stringBuilder(), language.formatHelpers(), language.span(), language.array(),
                selected.contains(STRING_SOURCE) ? verifyStringDeclaration(language.units()) : null);
    }

    private static String verifyStringDeclaration(List<CheckedUnit> units) {
        var syntax = declarations(units, STRING_SOURCE).stream()
                .filter(Tree.ClassDefinition.class::isInstance).map(Tree.ClassDefinition.class::cast)
                .filter(tree -> "String".equals(tree.getDeclarationModel().getName())).findFirst().orElseThrow();
        var model = syntax.getDeclarationModel();
        require(model == syntax.getUnit().getStringDeclaration() && model.isShared() && model.isNative()
                && model.isToplevel() && model.getQualifiedNameString().equals("ceylon.language::String"),
                "String native declaration");
        return model.getQualifiedNameString();
    }
    private static List<CheckedUnit> callableContracts(List<CheckedUnit> units) {
        verifyCallable(units);
        var syntax = (Tree.InterfaceDefinition) declarations(units, CALLABLE).getFirst();
        var pending = new java.util.ArrayDeque<org.eclipse.ceylon.model.typechecker.model.Type>();
        for (var parameter : syntax.getDeclarationModel().getTypeParameters())
            pending.addAll(parameter.getSatisfiedTypes());
        var selected = new java.util.LinkedHashSet<CheckedUnit>();
        while (!pending.isEmpty()) {
            var type = pending.removeFirst().resolveAliases();
            if (type.isUnion()) { pending.addAll(type.getCaseTypes()); continue; }
            if (type.isIntersection()) { pending.addAll(type.getSatisfiedTypes()); continue; }
            pending.addAll(type.getTypeArgumentList());
            if (!(type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Interface owner)) continue;
            var source = units.stream().filter(unit -> unit.compilationUnit().getUnit() == owner.getUnit())
                    .filter(unit -> VerifiedSequences.PINS.stream().anyMatch(pin -> pin.source().equals(unit.sourceName())))
                    .findFirst().orElse(null);
            if (source == null || !selected.add(source)) continue;
            pending.addAll(owner.getSatisfiedTypes());
            for (var member : owner.getMembers()) {
                if (!(member instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration formal) || !formal.isFormal()) continue;
                pending.add(formal.getType());
                if (formal instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                    for (var list : method.getParameterLists()) for (var argument : list.getParameters()) pending.add(argument.getType());
            }
        }
        return List.copyOf(selected);
    }

    private static void verifyCallable(List<CheckedUnit> units) {
        var declarations = declarations(units, CALLABLE);
        require(declarations.size() == 1 && declarations.getFirst() instanceof Tree.InterfaceDefinition,
                "Callable native header");
        var syntax = (Tree.InterfaceDefinition) declarations.getFirst();
        var model = syntax.getDeclarationModel();
        var unit = syntax.getUnit();
        var parameters = model.getTypeParameters();
        require(model == unit.getCallableDeclaration() && model.isNative() && model.isShared()
                && syntax.getInterfaceBody().getStatements().isEmpty() && parameters.size() == 2
                && parameters.getFirst().getName().equals("Return") && parameters.getFirst().isCovariant()
                && parameters.getLast().getName().equals("Arguments") && parameters.getLast().isContravariant()
                && parameters.getLast().getSatisfiedTypes().size() == 1
                && parameters.getLast().getSatisfiedTypes().getFirst().isExactly(unit.getSequentialType(unit.getAnythingType())),
                "Callable native header variance and argument bound");
    }

    static Function verifyClassNameHeader(List<CheckedUnit> units) {
        var headers = declarations(units, CLASS_NAME);
        require(headers.size() == 1 && headers.getFirst() instanceof Tree.MethodDeclaration, "className native header");
        var method = (Tree.MethodDeclaration) headers.getFirst();
        var function = method.getDeclarationModel();
        var unit = method.getUnit();
        require(function == unit.getLanguageModuleDeclaration("className") && function.isShared()
                && function.isNativeHeader() && method.getSpecifierExpression() == null
                && function.getTypeParameters().isEmpty() && function.getType().isExactly(unit.getStringType())
                && function.getParameterLists().size() == 1, "className native header");
        var parameters = function.getFirstParameterList().getParameters();
        require(parameters.size() == 1 && parameters.getFirst().getName().equals("obj")
                && parameters.getFirst().getType().isExactly(unit.getAnythingType())
                && !parameters.getFirst().isSequenced() && !parameters.getFirst().isDefaulted(), "className parameter");
        var applied = method.getAnnotationList().getAnnotations();
        for (var name : List.of("shared", "native")) {
            var constructor = unit.getLanguageModuleDeclaration(name);
            require(applied.stream().anyMatch(a -> a.getPrimary() instanceof Tree.BaseMemberExpression member
                    && member.getDeclaration() == constructor), "className " + name + " annotation");
        }
        return function;
    }

    private static List<Tree.Declaration> declarations(List<CheckedUnit> units, String source) {
        return units.stream().filter(unit -> unit.sourceName().equals(source)).findFirst().orElseThrow()
                .compilationUnit().getDeclarations();
    }

    public static AnnotationProjection verifiedExportAliases(VerifiedLanguageSourceSet.Result selection) {
        var source = "language/src/ceylon/language/annotations.ceylon";
        require(PINS.get(ANNOTATIONS).equals(selection.sourceDigests().get(source)), "pinned annotations source");
        return project(declarations(selection.units().stream().map(VerifiedLanguageSourceSet.UnitResult::unit).toList(),
                source), "AliasesAnnotation", "aliases");
    }

    private static AnnotationProjection project(List<Tree.Declaration> declarations, String name, String sequenceName) {
        var syntax = declarations.stream().filter(Tree.ClassDefinition.class::isInstance)
                .map(Tree.ClassDefinition.class::cast).filter(c -> name.equals(c.getDeclarationModel().getName()))
                .findFirst().orElseThrow();
        var model = syntax.getDeclarationModel();
        var unit = model.getUnit();
        require(model == unit.getLanguageModuleDeclaration(name) && model.isAnnotation() && model.isShared()
                && model.getType().getSupertype((TypeDeclaration) unit.getLanguageModuleDeclaration("OptionalAnnotation")) != null,
                name + " optional annotation");
        var parameters = model.getParameterList().getParameters();
        require(parameters.size() == (sequenceName == null ? 0 : 1), name + " parameters");
        Optional<String> sequence = Optional.empty();
        if (sequenceName != null) {
            var parameter = parameters.getFirst();
            require(parameter.getName().equals(sequenceName) && parameter.isSequenced() && !parameter.isAtLeastOne()
                    && unit.getIteratedType(parameter.getType()).isExactly(unit.getStringType()), name + " String* parameter");
            sequence = Optional.of(parameter.getName());
        }
        var constrained = model.getType().getSupertype((TypeDeclaration) unit.getLanguageModuleDeclaration("ConstrainedAnnotation"));
        var programElement = constrained.getTypeArgumentList().get(2);
        var targets = EnumSet.noneOf(ElementType.class);
        // Derived from the legacy Apache-2.0 ClassTransformer.transformAnnotationConstraints.
        if (covers(programElement, unit, "InterfaceDeclaration", "ClassDeclaration", "ClassWithInitializerDeclaration",
                "ClassWithConstructorsDeclaration", "Package", "Module", "AliasDeclaration")) targets.add(ElementType.TYPE);
        if (covers(programElement, unit, "ValueDeclaration", "FunctionDeclaration")) {
            targets.add(ElementType.METHOD);
            targets.add(ElementType.PARAMETER);
        }
        if (covers(programElement, unit, "CallableConstructorDeclaration")) targets.add(ElementType.CONSTRUCTOR);
        if (covers(programElement, unit, "ValueConstructorDeclaration", "SetterDeclaration")) targets.add(ElementType.METHOD);
        if (covers(programElement, unit, "Import")) targets.add(ElementType.FIELD);
        return new AnnotationProjection(model.getName() + "$annotation$", targets, sequence);
    }

    private static boolean covers(Type constraint, Unit unit, String... names) {
        return Arrays.stream(names).map(unit::getLanguageModuleDeclarationDeclaration)
                .map(TypeDeclaration.class::cast).anyMatch(declaration -> constraint.covers(declaration.getType()));
    }

    private static void require(boolean condition, String description) {
        if (!condition) throw new IllegalStateException("Pinned language slice declaration mismatch: " + description);
    }

    public VerifiedFinishedUnit finished() { return finished; }
    public VerifiedComparisonUnit comparison() { return comparison; }
    public VerifiedComparableUnit comparable() { return comparable; }
    public List<VerifiedLanguageFunction> extrema() { return extrema; }
    public List<CheckedUnit> orderingUnits() {
        var units = new ArrayList<>(List.of(comparison.unit(), comparable.unit()));
        for (var function : extrema) units.add(function.unit());
        return List.copyOf(units);
    }
    public VerifiedLanguageFunction everyPair() { return everyPair; }
    public List<AnnotationProjection> annotations() { return annotations; }
    public String nativeName() { return nativeName; }
    public String stringDeclaration() { return stringDeclaration; }
    public List<VerifiedJvmLeaves.Body> jvmLeaves() { return jvmLeaves; }
    public List<VerifiedJvmLeaves.Publication> publishedJvmDeclarations() { return publishedJvmDeclarations; }
    public List<VerifiedRuntimeObjects> runtimeObjects() { return runtimeObjects; }
    public VerifiedNativeNumbers nativeNumbers() { return nativeNumbers; }
    public List<VerifiedNumericUnit> numericProtocols() { return numericProtocols; }
    public VerifiedInitializationError initializationError() { return initializationError; }
    public VerifiedStreamUnit iterator() { return iterator; }
    public VerifiedStreamUnit iterable() { return iterable; }
    public CheckedUnit iterationParent() { return iterationParent; }
    public List<CheckedUnit> callableContracts() { return callableContracts; }
    public List<CheckedUnit> booleanUnits() { return booleanUnits; }
    public CheckedUnit nativeBases() { return nativeBases; }
    public VerifiedNominalRuntime nominalRuntime() { return nominalRuntime; }
    public VerifiedCharacterRuntime characterRuntime() { return characterRuntime; }
    public VerifiedSequences emptySequenceRuntime() { return emptySequenceRuntime; }
    public VerifiedSequences.Owner emptyIterator() { return emptyIterator; }
    public VerifiedEmptyOrSingleton emptyOrSingleton() { return emptyOrSingleton; }
    public VerifiedNullRuntime nullRuntime() { return nullRuntime; }
    public static Map<String, String> sourceDigests() {
        var digests = new TreeMap<String, String>();
        PINS.forEach((name, digest) -> digests.put("language/src/" + name.substring(LanguageBootstrap.ROOT.length()), digest));
        return Collections.unmodifiableMap(digests);
    }
    public static Map<String, String> comparisonSourceDigests() {
        return Map.of("language/src/" + VerifiedComparisonUnit.SOURCE.substring(LanguageBootstrap.ROOT.length()),
                VerifiedComparisonUnit.SHA256);
    }
    public static Map<String, String> finishedSourceDigests() {
        return Map.of("language/src/" + VerifiedFinishedUnit.SOURCE.substring(LanguageBootstrap.ROOT.length()),
                VerifiedFinishedUnit.SHA256);
    }
    public static Map<String, String> comparableSourceDigests() {
        return Map.of("language/src/" + VerifiedComparableUnit.SOURCE.substring(LanguageBootstrap.ROOT.length()),
                VerifiedComparableUnit.SHA256);
    }
    public static Map<String, String> extremaSourceDigests() {
        var digests = new TreeMap<String, String>();
        EXTREMA_PINS.forEach((name, digest) -> digests.put("language/src/" + name.substring(LanguageBootstrap.ROOT.length()), digest));
        return Collections.unmodifiableMap(digests);
    }
}
