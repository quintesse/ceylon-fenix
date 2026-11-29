package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;

final class InternalMapRuntimeProduct {
    static final String NATIVE = "language/runtime/org/eclipse/ceylon/compiler/java/language/InternalMap.java";
    static final String SHA = "bd20279d0b7690d5bce05161b8a23d6d90cc0503914da0923f1e8d102315e4c0";
    static final String NATIVE_PATH = NATIVE.substring("language/runtime/".length());
    static final String OWNER = "org.eclipse.ceylon.compiler.java.language.InternalMap";
    static final String MAP_TYPE = "ceylon.language.Map";
    static final String CORRESPONDENCE_TYPE = "ceylon.language.Correspondence";
    static final String COLLECTION_TYPE = "ceylon.language.Collection";
    static final String BINDINGS = "checked-map-bindings.tsv";
    static final String RECORD = "META-INF/ceylon-fenix/" + BINDINGS;
    private static final String LANGUAGE = "language/src/ceylon/language/";
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String ITERABLE = "Lceylon/language/Iterable;";
    private static final String COLLECTION_SOURCE = LANGUAGE + "Collection.ceylon";
    private static final String CORRESPONDENCE_SOURCE = LANGUAGE + "Correspondence.ceylon";
    private static final String MAP_SOURCE = LANGUAGE + "Map.ceylon";
    private static final String BASE_SOURCE = LANGUAGE + "impl/bases.ceylon";
    private static final Map<String, String> PINS = Map.of(
            LANGUAGE + "Map.ceylon", "4ffbd2028f735078666a2d84a93a79518b2d565591595aa782bab6fda22596f3",
            LANGUAGE + "Correspondence.ceylon", "d29dfc1507eb0f66a45acfb903d7cabcfb9f805aecb10f0eaaec53f3b8d68284",
            LANGUAGE + "Collection.ceylon", "e5d0cb0933099814a9f805935f7a200df3c77724b2b8e44086b9759d634c976a",
            LANGUAGE + "impl/bases.ceylon", "48b7c07da3e9c706d9973374fcd4c29174de15b806d5c1f6e27c1402f86f360d");

    private InternalMapRuntimeProduct() {}

    static void stage(Path sources, Collection<Path> javaFiles, VerifiedLanguageSourceSet.Result selection,
                      byte[] raw, Map<String, String> provenance, SummaryRuntimeProduct summary, KeyViewsRuntimeProduct keys,
                      MapItemsRuntimeProduct items, CorrespondenceCompanionProduct companion,
                      IterableCompanionProduct iterableCompanion) throws IOException {
        for (var pin : PINS.entrySet()) {
            if (!pin.getValue().equals(selection.sourceDigests().get(pin.getKey())))
                throw new IOException("Unexpected checked Map source fingerprint: " + pin.getKey());
            provenance.put(pin.getKey(), pin.getValue());
        }
        var map = owner(selection, "Map.ceylon", "Map");
        var correspondence = owner(selection, "Correspondence.ceylon", "Correspondence");
        var collection = owner(selection, "Collection.ceylon", "Collection");
        var base = owner(selection, "impl/bases.ceylon", "BaseMap");
        verify(map, correspondence, collection, base);
        var mapFace = (Tree.InterfaceDefinition) map;
        var correspondenceFace = (Tree.InterfaceDefinition) correspondence;
        verifyLookup(mapFace);
        verifyMembership(mapFace);
        verifyCorrespondence(correspondenceFace);
        verifyCollection((Tree.InterfaceDefinition) collection);
        var mapSource = MAP.formatted(metadata(map)).replace("    @Override Map<? extends Key, ? extends Item> $clone();", summary.mapClone());
        write(sources, javaFiles, "ceylon/language/Map.java",
                iterableCompanion.mappedItems(addMember(mapSource, keys.mapGetter() + items.mapMembers())));
        companion.defineCorrespondence(addMember(CORRESPONDENCE.formatted(metadata(correspondence)), keys.correspondenceGetter()));
        write(sources, javaFiles, "ceylon/language/Collection.java", COLLECTION.formatted(metadata(collection)));
        var baseSource = BASE.formatted(metadata(base))
                .replace("    private final TypeDescriptor item;", "    private final TypeDescriptor key;\n    private final TypeDescriptor item;")
                .replace("{ this.item = item; }", "{ this.key = key; this.item = item; }")
                .replace("    @Override public final TypeDescriptor $correspondenceItem$()",
                        "    @Override public final TypeDescriptor $mapKey$() { return key; }\n"
                        + "    @Override public final TypeDescriptor $correspondenceItem$()");
        write(sources, javaFiles, "ceylon/language/impl/BaseMap.java", addMember(baseSource, items.baseMembers()));
        var nativeSource = sources.resolve(NATIVE_PATH);
        Files.createDirectories(nativeSource.getParent());
        javaFiles.add(Files.write(nativeSource, raw, java.nio.file.StandardOpenOption.CREATE_NEW));
        provenance.put(NATIVE, SHA);
    }

    private static String addMember(String source, String member) {
        int close = source.lastIndexOf("\n}");
        return source.substring(0, close) + "\n" + member + source.substring(close);
    }

    private static void write(Path sources, Collection<Path> javaFiles, String name, String source) throws IOException {
        var file = sources.resolve(name);
        Files.createDirectories(file.getParent());
        javaFiles.add(Files.writeString(file, source, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE_NEW));
    }

    private static Tree.Declaration owner(VerifiedLanguageSourceSet.Result selection, String path, String name) {
        return SelectedArrayRuntimeProduct.unit(selection, LANGUAGE + path).unit().compilationUnit().getDeclarations().stream()
                .filter(declaration -> declaration.getDeclarationModel().getName().equals(name)).findFirst().orElseThrow();
    }

    private static String metadata(Tree.Declaration node) {
        return CheckedEmissionRuntimeProduct.checkedTypeMetadata((ClassOrInterface) node.getDeclarationModel());
    }

    private static void verify(Tree.Declaration map, Tree.Declaration correspondence, Tree.Declaration collection,
                               Tree.Declaration base) {
        var unit = map.getUnit();
        var m = (ClassOrInterface) map.getDeclarationModel();
        var c = (ClassOrInterface) correspondence.getDeclarationModel();
        var group = (ClassOrInterface) collection.getDeclarationModel();
        var b = (ClassOrInterface) base.getDeclarationModel();
        var key = m.getTypeParameters().getFirst();
        var item = m.getTypeParameters().getLast();
        require(m == unit.getMapDeclaration() && c == unit.getCorrespondenceDeclaration()
                && m.isShared() && c.isShared() && group.isShared() && b.isShared() && b.isAbstract()
                && key.isCovariant() && item.isCovariant() && key.getDefaultTypeArgument().isObject()
                && item.getDefaultTypeArgument().isAnything() && key.getSatisfiedTypes().getFirst().isObject(),
                "canonical Map declaration, bounds and defaults");
        require(m.getType().getSupertype(c).isExactly(c.appliedType(null, List.of(unit.getObjectType(), item.getType())))
                && m.getType().getSupertype(group).isExactly(group.appliedType(null, List.of(unit.getEntryType(key.getType(), item.getType()))))
                && group.getType().getSupertype(unit.getIterableDeclaration()).isExactly(unit.getIterableDeclaration().appliedType(
                        null, List.of(group.getTypeParameters().getFirst().getType(), unit.getNullType())))
                && group.getType().getSupertype(unit.getCategoryDeclaration()).isExactly(unit.getCategoryDeclaration().appliedType(
                        null, List.of(unit.getObjectType()))), "applied collection parents");
        require(c.getTypeParameters().getFirst().isContravariant() && c.getTypeParameters().getLast().isCovariant()
                && c.getTypeParameters().getFirst().getSatisfiedTypes().getFirst().isObject()
                && c.getTypeParameters().getLast().getDefaultTypeArgument().isAnything()
                && b.getExtendedType().isObject() && b.getSatisfiedTypes().size() == 1
                && b.getSatisfiedTypes().getFirst().isExactly(m.appliedType(null, b.getTypeParameters().stream().map(p -> p.getType()).toList()))
                && ((Tree.ClassDefinition) base).getClassBody().getStatements().isEmpty(), "empty BaseMap body and correspondence parameters");
        for (var member : List.of("get", "defines")) {
            var slot = m.getDirectMember(member, null, false);
            require(slot.isFormal() && slot.isActual() && slot.getRefinedDeclaration() == c.getDirectMember(member, null, false),
                    "Map refinement " + member);
        }
        require(m.getDirectMember("clone", null, false).isDefault()
                && group.getDirectMember("clone", null, false).isFormal(), "Map and Collection clone dispatch");
    }

    private static Tree.Declaration member(Tree.InterfaceDefinition owner, String name) {
        var declaration = owner.getDeclarationModel().getDirectMember(name, null, false);
        return owner.getInterfaceBody().getStatements().stream().filter(Tree.Declaration.class::isInstance)
                .map(Tree.Declaration.class::cast).filter(node -> node.getDeclarationModel() == declaration)
                .findFirst().orElseThrow();
    }

    private static Declaration parameter(Tree.AnyMethod method, int index) {
        return method.getDeclarationModel().getFirstParameterList().getParameters().get(index).getModel();
    }

    private static Tree.Term returned(Tree.Block block) {
        return ((Tree.Return) block.getStatements().getFirst()).getExpression().getTerm();
    }

    private static boolean reference(Tree.Term term, Declaration original) {
        if (!(term instanceof Tree.BaseMemberExpression read)) return false;
        var actual = read.getDeclaration();
        while (actual instanceof org.eclipse.ceylon.model.typechecker.model.Value value && value.getOriginalDeclaration() != null)
            actual = value.getOriginalDeclaration();
        return actual == original;
    }

    private static boolean call(Tree.Term term, Declaration target, Declaration argument) {
        return term instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.StaticMemberOrTypeExpression primary
                && primary.getDeclaration() == target
                && invocation.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument input
                && reference(input.getExpression().getTerm(), argument);
    }

    private static boolean returnsBoolean(Tree.Block block, boolean result) {
        var term = returned(block);
        return reference(term, term.getUnit().getLanguageModuleDeclaration(result ? "true" : "false"));
    }

    private static Tree.Term booleanCondition(Tree.IfClause clause) {
        return ((Tree.BooleanCondition) clause.getConditionList().getConditions().getFirst()).getExpression().getTerm();
    }

    private static void verifyLookup(Tree.InterfaceDefinition map) {
        var body = (Tree.MethodDefinition) member(map, "getOrDefault");
        var key = parameter(body, 0);
        var fallback = parameter(body, 1);
        var defines = member(map, "defines").getDeclarationModel();
        var get = member(map, "get").getDeclarationModel();
        var defined = (Tree.IfStatement) body.getBlock().getStatements().getFirst();
        var present = (Tree.IfStatement) defined.getIfClause().getBlock().getStatements().getFirst();
        var exists = (Tree.ExistsCondition) present.getIfClause().getConditionList().getConditions().getFirst();
        var item = (Tree.Variable) exists.getVariable();
        var absentValue = present.getElseClause().getBlock().getStatements();
        var assertion = (Tree.Assertion) absentValue.getFirst();
        var tested = (Tree.IsCondition) assertion.getConditionList().getConditions().getFirst();
        var nullValue = map.getUnit().getNullValueDeclaration();
        var itemType = map.getDeclarationModel().getTypeParameters().getLast().getType();
        var defaultType = body.getDeclarationModel().getTypeParameters().getFirst().getType();
        require(absentValue.size() == 2 && body.getDeclarationModel().isDefault()
                && body.getDeclarationModel().getType().isExactly(org.eclipse.ceylon.model.typechecker.model.ModelUtil.union(
                        List.of(itemType, defaultType), map.getUnit()))
                && call(booleanCondition(defined.getIfClause()), defines, key)
                && call(item.getSpecifierExpression().getExpression().getTerm(), get, key)
                && reference(returned(present.getIfClause().getBlock()), item.getDeclarationModel())
                && tested.getType().getTypeModel().isExactly(itemType)
                && reference(tested.getVariable().getSpecifierExpression().getExpression().getTerm(), nullValue)
                && reference(((Tree.Return) absentValue.getLast()).getExpression().getTerm(), nullValue)
                && reference(returned(defined.getElseClause().getBlock()), fallback), "ordered defines, get, null assertion and fallback");

        var clone = (Tree.MethodDeclaration) member(map, "clone");
        var factory = (Tree.InvocationExpression) clone.getSpecifierExpression().getExpression().getTerm();
        require(factory.getPrimary() instanceof Tree.QualifiedMemberExpression method
                && method.getPrimary() instanceof Tree.Package
                && method.getDeclaration() == map.getUnit().getLanguageModuleDeclaration("map")
                && factory.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument arg
                && arg.getExpression().getTerm() instanceof Tree.This, "deferred Map clone factory");
    }

    private static void verifyMembership(Tree.InterfaceDefinition map) {
        var contains = (Tree.MethodDefinition) member(map, "contains");
        var statements = contains.getBlock().getStatements();
        var checkEntry = (Tree.IfStatement) statements.getFirst();
        var test = (Tree.IsCondition) checkEntry.getIfClause().getConditionList().getConditions().getFirst();
        var unit = map.getUnit();
        var body = checkEntry.getIfClause().getBlock().getStatements();
        var destructure = (Tree.Destructure) ((Tree.LetStatement) body.getFirst()).getVariables().getFirst();
        var pattern = (Tree.KeyValuePattern) destructure.getPattern();
        var key = ((Tree.VariablePattern) pattern.getKey()).getVariable().getDeclarationModel();
        var it = ((Tree.VariablePattern) pattern.getValue()).getVariable().getDeclarationModel();
        var defined = (Tree.IfStatement) body.getLast();
        var testBody = defined.getIfClause().getBlock().getStatements();
        var read = (Tree.AttributeDeclaration) testBody.getFirst();
        var item = read.getDeclarationModel();
        var choice = (Tree.IfExpression) ((Tree.Return) testBody.getLast()).getExpression().getTerm();
        var conditions = choice.getIfClause().getConditionList().getConditions();
        var equal = (Tree.EqualOp) choice.getIfClause().getExpression().getTerm();
        var samePresence = (Tree.EqualOp) choice.getElseClause().getExpression().getTerm();
        require(statements.size() == 2 && body.size() == 2 && testBody.size() == 2 && conditions.size() == 2
                && test.getType().getTypeModel().isExactly(unit.getEntryType(unit.getObjectType(), unit.getAnythingType()))
                && reference(test.getVariable().getSpecifierExpression().getExpression().getTerm(), parameter(contains, 0))
                && destructure.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression entry
                && entry.getDeclaration() == test.getVariable().getDeclarationModel()
                && call(booleanCondition(defined.getIfClause()), member(map, "defines").getDeclarationModel(), key)
                && call(read.getSpecifierOrInitializerExpression().getExpression().getTerm(), member(map, "get").getDeclarationModel(), key)
                && checksExistence(conditions.getFirst(), it) && checksExistence(conditions.getLast(), item)
                && reference(equal.getLeftTerm(), item) && reference(equal.getRightTerm(), it)
                && samePresence.getLeftTerm() instanceof Tree.Exists left && reference(left.getTerm(), it)
                && samePresence.getRightTerm() instanceof Tree.Exists right && reference(right.getTerm(), item)
                && reference(((Tree.Return) statements.getLast()).getExpression().getTerm(), unit.getLanguageModuleDeclaration("false")),
                "Entry test, destructuring, presence and equality");
    }

    private static boolean checksExistence(Tree.Condition condition, Declaration declaration) {
        return condition instanceof Tree.ExistsCondition exists
                && reference(((Tree.Variable) exists.getVariable()).getSpecifierExpression().getExpression().getTerm(), declaration);
    }

    static void verifyCorrespondence(Tree.InterfaceDefinition face) {
        var defines = member(face, "defines").getDeclarationModel();
        for (boolean every : List.of(false, true)) {
            var method = (Tree.MethodDefinition) member(face, every ? "definesEvery" : "definesAny");
            var loop = (Tree.ForStatement) method.getBlock().getStatements().getFirst();
            var iterator = (Tree.ValueIterator) loop.getForClause().getForIterator();
            var guard = (Tree.IfStatement) loop.getForClause().getBlock().getStatements().getFirst();
            var tested = booleanCondition(guard.getIfClause());
            if (every) tested = ((Tree.NotOp) tested).getTerm();
            require(method.getDeclarationModel().isDefault()
                    && reference(iterator.getSpecifierExpression().getExpression().getTerm(), parameter(method, 0))
                    && call(tested, defines, iterator.getVariable().getDeclarationModel())
                    && returnsBoolean(guard.getIfClause().getBlock(), !every)
                    && returnsBoolean(loop.getElseClause().getBlock(), every), "Correspondence short circuit " + every);
        }
        var method = (Tree.MethodDeclaration) member(face, "getAll");
        var result = (Tree.SequenceEnumeration) method.getSpecifierExpression().getExpression().getTerm();
        var expression = (Tree.Comprehension) result.getSequencedArgument().getPositionalArguments().getFirst();
        var loop = (Tree.ForComprehensionClause) expression.getInitialComprehensionClause();
        var iterator = (Tree.ValueIterator) loop.getForIterator();
        var yield = (Tree.ExpressionComprehensionClause) loop.getComprehensionClause();
        var unit = face.getUnit();
        var absent = method.getDeclarationModel().getTypeParameters().getFirst();
        var item = face.getDeclarationModel().getTypeParameters().getLast().getType();
        var key = face.getDeclarationModel().getTypeParameters().getFirst().getType();
        var iterable = unit.getIterableDeclaration();
        require(method.getDeclarationModel().isDefault()
                && absent.getSatisfiedTypes().getFirst().isExactly(unit.getNullType())
                && method.getDeclarationModel().getType().isExactly(iterable.appliedType(null, List.of(unit.getOptionalType(item), absent.getType())))
                && ((org.eclipse.ceylon.model.typechecker.model.TypedDeclaration) parameter(method, 0)).getType()
                        .isExactly(iterable.appliedType(null, List.of(key, absent.getType())))
                && reference(iterator.getSpecifierExpression().getExpression().getTerm(), parameter(method, 0))
                && call(yield.getExpression().getTerm(), member(face, "get").getDeclarationModel(), iterator.getVariable().getDeclarationModel()),
                "lazy getAll comprehension and kept Absent");
    }

    private static void verifyCollection(Tree.InterfaceDefinition face) {
        var empty = (Tree.AttributeDeclaration) member(face, "empty");
        var equal = (Tree.EqualOp) empty.getSpecifierOrInitializerExpression().getExpression().getTerm();
        var contains = (Tree.MethodDefinition) member(face, "contains");
        var loop = (Tree.ForStatement) contains.getBlock().getStatements().getFirst();
        var iterator = (Tree.ValueIterator) loop.getForClause().getForIterator();
        var elem = iterator.getVariable().getDeclarationModel();
        var guard = ((Tree.IfStatement) loop.getForClause().getBlock().getStatements().getFirst()).getIfClause();
        var conditions = guard.getConditionList().getConditions();
        var tested = (Tree.EqualOp) ((Tree.BooleanCondition) conditions.getLast()).getExpression().getTerm();
        require(reference(equal.getLeftTerm(), face.getDeclarationModel().getMember("size", null, false))
                && equal.getRightTerm() instanceof Tree.NaturalLiteral zero && zero.getText().equals("0")
                && iterator.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This
                && conditions.size() == 2 && checksExistence(conditions.getFirst(), elem)
                && reference(tested.getLeftTerm(), elem) && reference(tested.getRightTerm(), parameter(contains, 0))
                && returnsBoolean(guard.getBlock(), true) && returnsBoolean(loop.getElseClause().getBlock(), false),
                "Collection size and ordered nullable membership");
    }

    private static void require(boolean condition, String shape) {
        if (!condition) throw new IllegalStateException("Unexpected checked InternalMap contract: " + shape);
    }

    static void record(Path classes, VerifiedLanguageSourceSet.Result selection) throws IOException {
        var record = new StringBuilder("source\tsha256\tselection\tclass_entry\tclass_sha256\n");
        for (var input : List.of(
                new Output(LANGUAGE + "Collection.ceylon", COLLECTION_TYPE, "selected checked collection defaults"),
                new Output(LANGUAGE + "Correspondence.ceylon", CORRESPONDENCE_TYPE, "selected checked correspondence defaults"),
                new Output(LANGUAGE + "Correspondence.ceylon", CORRESPONDENCE_TYPE + "$Lookups", "lazy checked comprehension"),
                new Output(LANGUAGE + "Correspondence.ceylon", CORRESPONDENCE_TYPE + "$Lookups$1", "ordered virtual lookup cursor"),
                new Output(LANGUAGE + "Map.ceylon", MAP_TYPE, "selected checked map defaults including clone"),
                new Output(LANGUAGE + "impl/bases.ceylon", "ceylon.language.impl.BaseMap", "checked base and reification"),
                new Output(NATIVE, OWNER, "unchanged whole native owner"),
                new Output(NATIVE, OWNER + "$MapIterator", "unchanged whole native cursor"))) {
            var binary = input.owner().replace('.', '/');
            var path = binary + ".class";
            var data = Files.readAllBytes(classes.resolve(path));
            var actual = ClassFile.of().parse(data);
            var fileName = actual.findAttribute(java.lang.classfile.Attributes.sourceFile()).orElseThrow().sourceFile().stringValue();
            var simpleOwner = input.owner().substring(input.owner().lastIndexOf('.') + 1).split("\\$", -1)[0];
            if (!actual.thisClass().asInternalName().equals(binary) || !fileName.equals(simpleOwner + ".java"))
                throw new IOException("Unexpected compiled Map owner " + path);
            record.append(input.source()).append('\t').append(input.source().equals(NATIVE) ? SHA : PINS.get(input.source()))
                    .append('\t').append(input.selection()).append('\t').append(path).append('\t').append(NativeNumbers.digest(data)).append('\n');
        }
        var map = "ceylon/language/Map";
        var nativeOwner = NATIVE_PATH.substring(0, NATIVE_PATH.length() - ".java".length());
        requireCall(classes, map, "getOrDefault", map, "defines", "(Ljava/lang/Object;)Z");
        requireCall(classes, map, "getOrDefault", map, "get", "(Ljava/lang/Object;)Ljava/lang/Object;");
        requireCall(classes, map, "$clone", "ceylon/language/map_", "map", SummaryRuntimeProduct.DEFAULT_FACTORY);
        requireCall(classes, nativeOwner + "$MapIterator", "next", "ceylon/language/Entry", "<init>",
                "(" + DESCRIPTOR + DESCRIPTOR + "Ljava/lang/Object;Ljava/lang/Object;)V");
        requireCall(classes, nativeOwner + "$MapIterator", "next", "ceylon/language/finished_", "get_", "()Lceylon/language/Finished;");
        requireCall(classes, nativeOwner, "$clone", "java/util/HashMap", "<init>", "(Ljava/util/Map;)V");
        Files.writeString(classes.resolve(RECORD), record.toString(), StandardCharsets.UTF_8);
        var methods = List.of(
                new Slot(COLLECTION_SOURCE, "clone", COLLECTION_TYPE, "$clone", "()Lceylon/language/Collection;", "formal"),
                new Slot(COLLECTION_SOURCE, "empty", COLLECTION_TYPE, "getEmpty", "()Z", "checked default"),
                new Slot(COLLECTION_SOURCE, "contains", COLLECTION_TYPE, "contains", "(" + OBJECT + ")Z", "checked default"),
                new Slot(CORRESPONDENCE_SOURCE, "get", CORRESPONDENCE_TYPE, "get", "(" + OBJECT + ")" + OBJECT, "formal"),
                new Slot(CORRESPONDENCE_SOURCE, "defines", CORRESPONDENCE_TYPE, "defines", "(" + OBJECT + ")Z", "formal"),
                new Slot(CORRESPONDENCE_SOURCE, "definesEvery", CORRESPONDENCE_TYPE, "definesEvery", "(" + ITERABLE + ")Z", "checked default"),
                new Slot(CORRESPONDENCE_SOURCE, "definesAny", CORRESPONDENCE_TYPE, "definesAny", "(" + ITERABLE + ")Z", "checked default"),
                new Slot(CORRESPONDENCE_SOURCE, "getAll", CORRESPONDENCE_TYPE, "getAll", "(" + DESCRIPTOR + ITERABLE + ")" + ITERABLE, "checked default"),
                new Slot(MAP_SOURCE, "get", MAP_TYPE, "get", "(" + OBJECT + ")" + OBJECT, "formal refinement"),
                new Slot(MAP_SOURCE, "defines", MAP_TYPE, "defines", "(" + OBJECT + ")Z", "formal refinement"),
                new Slot(MAP_SOURCE, "contains", MAP_TYPE, "contains", "(" + OBJECT + ")Z", "checked default"),
                new Slot(MAP_SOURCE, "getOrDefault", MAP_TYPE, "getOrDefault", "(" + DESCRIPTOR + OBJECT + OBJECT + ")" + OBJECT, "checked default"),
                new Slot(MAP_SOURCE, "clone", MAP_TYPE, "$clone", "()Lceylon/language/Map;", "checked default"),
                new Slot(CORRESPONDENCE_SOURCE, "keys", CORRESPONDENCE_TYPE, "getKeys", KeyViewsRuntimeProduct.CORRESPONDENCE_KEYS_DESC, "checked default"),
                new Slot(MAP_SOURCE, "keys", MAP_TYPE, "getKeys", KeyViewsRuntimeProduct.MAP_KEYS_DESC, "checked refinement"),
                new Slot(MAP_SOURCE, "keys", MAP_TYPE, "getKeys", KeyViewsRuntimeProduct.CORRESPONDENCE_KEYS_DESC, "javac bridge"),
                new Slot(NATIVE, "", OWNER, "<init>", "(" + DESCRIPTOR + DESCRIPTOR + "Ljava/util/Map;)V", "native constructor"),
                new Slot(NATIVE, "", OWNER, "get", "(" + OBJECT + ")" + OBJECT, "native"),
                new Slot(NATIVE, "", OWNER, "defines", "(" + OBJECT + ")Z", "native"),
                new Slot(NATIVE, "", OWNER, "getEmpty", "()Z", "native"),
                new Slot(NATIVE, "", OWNER, "getSize", "()J", "native"),
                new Slot(NATIVE, "", OWNER, "iterator", "()Lceylon/language/Iterator;", "native"),
                new Slot(NATIVE, "", OWNER, "$getType$", "()" + DESCRIPTOR, "native"),
                new Slot(NATIVE, "", OWNER, "$clone", "()L" + nativeOwner + ";", "native"),
                new Slot(NATIVE, "", OWNER, "$clone", "()Lceylon/language/Map;", "javac bridge"),
                new Slot(NATIVE, "", OWNER, "$clone", "()Lceylon/language/Collection;", "javac bridge"),
                new Slot(NATIVE, "", OWNER + "$MapIterator", "next", "()" + OBJECT, "native"));
        var slots = new StringBuilder("source\tline\tdeclaration\towner\tmember\tdescriptor\trole\n");
        for (var method : methods) {
            var path = classes.resolve(method.owner().replace('.', '/') + ".class");
            var actual = ClassFile.of().parse(path).methods().stream()
                    .filter(candidate -> candidate.methodName().equalsString(method.member())
                            && candidate.methodType().equalsString(method.descriptor())).findFirst().orElseThrow();
            if (actual.flags().has(java.lang.reflect.AccessFlag.BRIDGE) != method.role().equals("javac bridge")
                    || actual.flags().has(java.lang.reflect.AccessFlag.ABSTRACT)
                            != (method.role().startsWith("formal") || method.role().equals("native refinement required")))
                throw new IOException("Unreconciled Map formal, body or bridge: " + method);
            var line = method.declaration().isEmpty() ? "" : Integer.toString(SelectedArrayRuntimeProduct.unit(selection, method.source())
                    .declarations().stream().filter(branch -> branch.line() == sourceLine(selection, method))
                    .findFirst().orElseThrow().line());
            slots.append(method.source()).append('\t').append(line).append('\t').append(method.declaration()).append('\t')
                    .append(method.owner()).append('\t').append(method.member()).append('\t').append(method.descriptor())
                    .append('\t').append(method.role()).append('\n');
        }
        Files.writeString(classes.resolve("META-INF/ceylon-fenix/checked-map-members.tsv"), slots, StandardCharsets.UTF_8);
        recordSelection(classes, selection, methods);
    }

    private record Slot(String source, String declaration, String owner, String member, String descriptor, String role) {}

    private static void recordSelection(Path classes, VerifiedLanguageSourceSet.Result result, List<Slot> slots) throws IOException {
        var report = new StringBuilder("source\tline\tdeclaration\tchecked_disposition\tselected_jvm\n");
        for (var source : List.of(COLLECTION_SOURCE, CORRESPONDENCE_SOURCE, MAP_SOURCE)) {
            var selected = new java.util.HashMap<Integer, String>();
            for (var slot : slots) if (slot.source().equals(source))
                selected.put(sourceLine(result, slot), slot.role());
            var file = source.substring(source.lastIndexOf('/') + 1);
            var name = file.substring(0, file.length() - ".ceylon".length());
            var checked = (Tree.InterfaceDefinition) owner(result, file, name);
            var first = checked.getIdentifier().getToken().getLine();
            var header = checked.getInterfaceBody().getToken().getLine();
            selected.put(first, "checked owner");
            if (!source.equals(COLLECTION_SOURCE))
                selected.put(member(checked, "keys").getIdentifier().getToken().getLine(), "checked keys getter");
            var unit = SelectedArrayRuntimeProduct.unit(result, source);
            var otherOwner = unit.declarations().stream().filter(branch -> branch.topLevel() && branch.line() > first)
                    .mapToInt(VerifiedLanguageSourceSet.Branch::line).min().orElse(java.lang.Integer.MAX_VALUE);
            for (var branch : unit.declarations()) {
                var status = selected.get(branch.line());
                if ((branch.syntax().equals("TypeParameterDeclaration") || branch.syntax().equals("TypeConstraint"))
                        && branch.line() <= header) status = "checked type parameter or bound";
                if (status == null) status = source.equals(CORRESPONDENCE_SOURCE) && branch.line() >= otherOwner
                        ? "see checked mutator allocations" : "omitted";
                report.append(source).append('\t').append(branch.line()).append('\t').append(branch.name()).append('\t')
                        .append(branch.disposition()).append('\t').append(status).append('\n');
            }
        }
        var base = owner(result, "impl/bases.ceylon", "BaseMap");
        report.append(BASE_SOURCE).append('\t').append(base.getIdentifier().getToken().getLine())
                .append("\tBaseMap\tCEYLON\tchecked owner and actual descriptor transport\n");
        Files.writeString(classes.resolve("META-INF/ceylon-fenix/checked-map-selection.tsv"), report, StandardCharsets.UTF_8);
    }

    private static int sourceLine(VerifiedLanguageSourceSet.Result result, Slot slot) {
        var file = slot.source().substring(slot.source().lastIndexOf('/') + 1);
        var name = file.substring(0, file.length() - ".ceylon".length());
        var definition = (Tree.InterfaceDefinition) owner(result, file, name);
        return member(definition, slot.declaration()).getIdentifier().getToken().getLine();
    }

    private record Output(String source, String owner, String selection) {}

    private static void requireCall(Path classes, String owner, String member, String target, String name, String descriptor)
            throws IOException {
        var compiled = ClassFile.of().parse(classes.resolve(owner + ".class"));
        if (compiled.methods().stream().filter(method -> method.methodName().equalsString(member))
                .flatMap(method -> method.code().orElseThrow().elementStream()).filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).noneMatch(call -> call.owner().asInternalName().equals(target)
                        && call.name().equalsString(name) && call.type().equalsString(descriptor)))
            throw new IOException("Missing compiled Map call " + owner + "." + member + " -> " + target + "." + name + descriptor);
    }

    private static final String COLLECTION = """
            package ceylon.language;

            %s
            public interface Collection<Element> extends Iterable<Element, Null>, Category<java.lang.Object> {
                long getSize();
                Collection<? extends Element> $clone();

                default boolean getEmpty() { return getSize() == 0; }

                @Override default boolean contains(java.lang.Object element) {
                    var cursor = iterator();
                    for (java.lang.Object elem; (elem = cursor.next()) != finished_.get_();) {
                        if (elem != null && elem.equals(element)) return true;
                    }
                    return false;
                }

                @Override default boolean containsEvery(Iterable<?,?> elements) {
                    return $ceylon$language$Category$impl().containsEvery(elements);
                }

                @Override default boolean containsAny(Iterable<?,?> elements) {
                    return $ceylon$language$Category$impl().containsAny(elements);
                }

                @Override default Category$impl<java.lang.Object> $ceylon$language$Category$impl() {
                    return new Category$impl<>(this);
                }
            }
            """;

    private static final String CORRESPONDENCE = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            %s
            public interface Correspondence<Key, Item> extends CorrespondenceReceiver<Key, Item> {
                Item get(Key key);
                boolean defines(Key key);

                TypeDescriptor $correspondenceItem$();

                default boolean definesEvery(Iterable<? extends Key, ?> keys) {
                    return $definesEvery$body$(this, keys);
                }

                static <Key> boolean $definesEvery$body$(CorrespondenceReceiver<Key, ?> receiver, Iterable<? extends Key, ?> keys) {
                    var cursor = keys.iterator();
                    for (java.lang.Object key; (key = cursor.next()) != finished_.get_();) {
                        @SuppressWarnings("unchecked") Key checked = (Key) key;
                        if (!receiver.defines(checked)) return false;
                    }
                    return true;
                }

                default boolean definesAny(Iterable<? extends Key, ?> keys) {
                    return $definesAny$body$(this, keys);
                }

                static <Key> boolean $definesAny$body$(CorrespondenceReceiver<Key, ?> receiver, Iterable<? extends Key, ?> keys) {
                    var cursor = keys.iterator();
                    for (java.lang.Object key; (key = cursor.next()) != finished_.get_();) {
                        @SuppressWarnings("unchecked") Key checked = (Key) key;
                        if (receiver.defines(checked)) return true;
                    }
                    return false;
                }

                default <Absent> Iterable<Item, Absent> getAll(TypeDescriptor absent, Iterable<? extends Key, Absent> keys) {
                    return $getAll$body$(this, keys, $correspondenceItem$(), absent);
                }

                static <Key,Item,Absent> Iterable<Item,Absent> $getAll$body$(CorrespondenceReceiver<Key,Item> receiver,
                        Iterable<? extends Key,? extends Absent> keys, TypeDescriptor item, TypeDescriptor absent) {
                    return new Lookups<>(receiver, keys, item, absent);
                }

                final class Lookups<Key,Item,Absent> implements Iterable<Item,Absent>, ReifiedType {
                    private final CorrespondenceReceiver<Key,Item> owner;
                    private final Iterable<? extends Key,? extends Absent> keys;
                    private final TypeDescriptor item;
                    private final TypeDescriptor absent;

                    private Lookups(CorrespondenceReceiver<Key,Item> owner, Iterable<? extends Key,? extends Absent> keys,
                                    TypeDescriptor item, TypeDescriptor absent) {
                        this.owner = owner;
                        this.keys = keys;
                        this.item = TypeDescriptor.union(item, TypeDescriptor.klass(Null.class));
                        this.absent = absent;
                    }

                    public TypeDescriptor $getType$() { return TypeDescriptor.klass(Iterable.class, item, absent); }

                    public Iterator<Item> iterator() {
                        var cursor = keys.iterator();
                        return new ceylon.language.impl.BaseIterator<Item>(item) {
                            private boolean exhausted;

                            @Override public java.lang.Object next() {
                                if (exhausted) return finished_.get_();
                                var key = cursor.next();
                                if (key == finished_.get_()) {
                                    exhausted = true;
                                    return key;
                                }
                                @SuppressWarnings("unchecked") Key checked = (Key) key;
                                return owner.get(checked);
                            }
                        };
                    }
                }
            }
            """;

    private static final String MAP = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            %s
            public interface Map<Key, Item> extends Collection<Entry<? extends Key, ? extends Item>>,
                    Correspondence<java.lang.Object, Item>, ReifiedType {
                @Override Item get(java.lang.Object key);
                @Override boolean defines(java.lang.Object key);
                @Override Map<? extends Key, ? extends Item> $clone();

                default <Default> java.lang.Object getOrDefault(TypeDescriptor defaultType, java.lang.Object key, Default fallback) {
                    if (defines(key)) {
                        var item = get(key);
                        if (item != null) return item;
                        if (!$correspondenceItem$().containsNull())
                            throw new AssertionError("Assertion failed: violated is Item null");
                        return null;
                    }
                    return fallback;
                }

                @Override default boolean contains(java.lang.Object element) {
                    if (element instanceof Entry<?,?> entry) {
                        var key = entry.getKey();
                        var it = entry.getItem();
                        if (defines(key)) {
                            var item = get(key);
                            return it != null && item != null ? item.equals(it) : (it != null) == (item != null);
                        }
                    }
                    return false;
                }
            }
            """;

    private static final String BASE = """
            package ceylon.language.impl;

            import ceylon.language.Map;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            %s
            public abstract class BaseMap<Key, Item> implements Map<Key, Item> {
                private final TypeDescriptor item;
                protected BaseMap(TypeDescriptor key, TypeDescriptor item) { this.item = item; }
                @Override public final TypeDescriptor $correspondenceItem$() { return item; }
            }
            """;
}
