package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.util.SourcePositions;
import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

final class EntryTupleMetamodelProduct {
    private static final String RECORDS = "META-INF/ceylon-fenix/";
    static final String RECORD = RECORDS + "checked-entry-tuple-metamodel.tsv";
    private static final String META = "org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel";
    private static final String META_DECLARATION = "ceylon/language/meta/declaration/";
    private static final String TUPLE_OWNER = "ceylon/language/Tuple";
    private static final String APPLICABLE_OWNER = "ceylon/language/meta/model/Applicable";
    private static final String ENTRY_OWNER = "ceylon/language/Entry";
    static final String TUPLE = "language/runtime/ceylon/language/Tuple.java";
    static final String TUPLE_SHA = "3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3";
    private static final String LANGUAGE = "language/src/ceylon/language/";
    private static final String META_MODEL = "ceylon/language/meta/model/";
    private static final String DESCRIPTOR = "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor";
    private record Input(String path, String digest, String name, int rows) {}
    private static final Input ENTRY = new Input("Entry.ceylon", "77cd9131e53c2f0920546baca671381e4fda5239dca408985a3c0972d5b06144", "Entry", 11);
    private static final Input APPLICABLE = new Input("meta/model/Applicable.ceylon", "dc4fbf3c53d7b9cc1ccf1b4916cbf4c8620e2c34e41928260646341f315a360c", "Applicable", 6);
    private static final Input VARIANCE = new Input("meta/declaration/Variance.ceylon", "cd7b9a8b43df67734524d03a5c12134c4c73b819c8c9487d3187f543ec768098", "Variance", 4);
    private static final Input ALIAS = new Input("meta/model/TypeArgument.ceylon", "fc7a59b7a289fdf1e9acc185408bfb041ea3001da774c881e43b15fda22a19d4", "TypeArgument", 1);
    private static final Input PRINT = new Input("print.ceylon", "5640189ca481da352b9980b2530699517dd128d8d2039f3a9427d8b3fd027102", "stringify", 0);
    private record Method(String name, int first, int last, String digest, List<String> arguments) {}
    private static final List<Method> METHODS = List.of(
            new Method("modelVarianceToMetaModel", 1542, 1556, "96d182209e57cf9da823350b17f9a9d51df169b030e08052bb23c193ef51ac14",
                    List.of("Map<TypeParameter, SiteVariance>", "TypeParameter")),
            new Method("collectArguments", 1847, 1859, "099babaf603364e88db28e85d84125a6f1bbf45e77294c99a8cd00e0ecb94aec",
                    List.of("ceylon.language.Iterable<? extends ceylon.language.Entry<? extends ceylon.language.String, ? extends Object>, ? extends Object>")),
            new Method("getModelVariance", 2045, 2053, "664695a64d9c586b3a454107d2d6c94e13777af27c4f811313dc05fcc715d4c8",
                    List.of("TypeParameter")));

    static final ScalarIr.Reference CLOSED_TYPE = new ScalarIr.Reference("ceylon.language.meta.model.Type");
    static final ScalarIr.Reference VARIANCE_TYPE = new ScalarIr.Reference("ceylon.language.meta.declaration.Variance");
    static final ScalarIr.Reference ENTRY_TYPE = new ScalarIr.Reference("ceylon.language.Entry");
    static final ScalarIr.Reference PAIR_TYPE = new ScalarIr.Reference("ceylon.language.Tuple");

    private EntryTupleMetamodelProduct() {}

    static Declaration model(Unit unit,
            String pkg, String name) {
        var module = unit.getPackage().getModule().getLanguageModule();
        return module.getDirectPackage(pkg).getDirectMember(name, null, false);
    }

    static ScalarIr.Kind component(Type type, Unit unit) {
        var t = type.resolveAliases();
        if (t.getDeclaration() == model(unit, "ceylon.language.meta.model", "Type")) {
            var argument = t.getTypeArgumentList().getFirst();
            if (t.getVarianceOverrides().isEmpty() && (argument.isNothing() || argument.isAnything())) return CLOSED_TYPE;
        }
        if (t.getDeclaration() == model(unit, "ceylon.language.meta.declaration", "Variance")) return VARIANCE_TYPE;
        if (t.isExactly(unit.getStringType())) return ScalarIr.Kind.STRING;
        if (t.isExactly(unit.getIntegerType())) return ScalarIr.Kind.INTEGER;
        if (t.isExactly(unit.getCharacterType())) return ScalarIr.Kind.CHARACTER;
        if (!t.isNothing() && t.isSubtypeOf(unit.getNullType())) return ScalarIr.Kind.NULL;
        if (t.isUnion() && t.getCaseTypes().size() == 2 && t.getCaseTypes().stream().anyMatch(caseType -> caseType.isExactly(unit.getNullType()))) {
            var other = t.getCaseTypes().stream().filter(caseType -> !caseType.isExactly(unit.getNullType())).findFirst().orElseThrow();
            var kind = component(other, unit);
            if (kind instanceof ScalarIr.Reference reference) return new ScalarIr.OptionalReference(reference);
            if (kind == ScalarIr.Kind.STRING) return ScalarIr.Kind.NULLABLE_STRING;
            if (kind == ScalarIr.Kind.INTEGER || kind == ScalarIr.Kind.CHARACTER)
                return new ScalarIr.OptionalValue(kind, kind == ScalarIr.Kind.INTEGER);
        }
        return null;
    }

    static boolean entry(Type type, Unit unit) {
        var t = type.resolveAliases();
        return t.getDeclaration() == unit.getEntryDeclaration() && t.getVarianceOverrides().isEmpty()
                && t.getTypeArgumentList().size() == 2
                && t.getTypeArgumentList().stream().allMatch(argument -> component(argument, unit) != null);
    }

    static boolean optionalEntry(Type type, Unit unit) {
        var resolved = type.resolveAliases();
        return resolved.isUnion() && resolved.getCaseTypes().size() == 2
                && resolved.getCaseTypes().stream().anyMatch(part -> part.isExactly(unit.getNullType()))
                && resolved.getCaseTypes().stream().anyMatch(part -> entry(part, unit));
    }

    static boolean pair(Type type, Unit unit) {
        var outer = type.resolveAliases();
        if (outer.getDeclaration() != unit.getTupleDeclaration() || !outer.getVarianceOverrides().isEmpty()) return false;
        var args = outer.getTypeArgumentList();
        if (args.size() != 3 || component(args.get(1), unit) == null) return false;
        var rest = args.getLast().resolveAliases();
        return rest.getDeclaration() == unit.getTupleDeclaration() && rest.getTypeArgumentList().size() == 3
                && component(rest.getTypeArgumentList().get(1), unit) != null && rest.getTypeArgumentList().getLast().isEmpty();
    }


    static String metamodel(CompilationUnitTree unit, SourcePositions positions, ClassTree owner, List<String> lines) {
        var output = new StringBuilder();
        for (var method : METHODS) {
            var ast = owner.getMembers().stream().filter(MethodTree.class::isInstance).map(MethodTree.class::cast)
                    .filter(candidate -> candidate.getName().contentEquals(method.name()))
                    .filter(candidate -> candidate.getParameters().stream().map(parameter -> parameter.getType().toString()).toList().equals(method.arguments()))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Missing original Metamodel member " + method.name()));
            var map = unit.getLineMap();
            var body = select(lines, method.first(), method.last());
            if (map.getLineNumber(positions.getStartPosition(unit, ast)) != method.first()
                    || map.getLineNumber(positions.getEndPosition(unit, ast) - 1) != method.last()
                    || !NativeNumbers.digest(body.getBytes(StandardCharsets.UTF_8)).equals(method.digest()))
                throw new IllegalStateException("Unexpected Metamodel span " + method.name());
            output.append(body);
        }
        return output.toString();
    }

    static Map<String, String> checked(VerifiedLanguageSourceSet.Result selection, Collection<Path> staged,
                                      Map<String, String> provenance, boolean varianceStaged) throws IOException {
        var sources = new TreeMap<String, String>();
        if (!varianceStaged) sources.putAll(CheckedEmissionRuntimeProduct.emitRegisteredVariance(selection, staged));
        for (var input : List.of(ENTRY, APPLICABLE, VARIANCE, ALIAS, PRINT)) {
            var source = LANGUAGE + input.path();
            if (!input.digest().equals(selection.sourceDigests().get(source)))
                throw new IOException("Missing checked source " + source);
            provenance.put(source, input.digest());
        }
        var entry = checkedClass(selection, ENTRY);
        var model = entry.getDeclarationModel();
        var unit = entry.getUnit();
        if (model != unit.getEntryDeclaration() || !model.isFinal() || !model.isSerializable()
                || model.getTypeParameters().size() != 2 || model.getTypeParameters().stream().anyMatch(type -> !type.isCovariant())
                || !model.getTypeParameters().getFirst().getSatisfiedTypes().getFirst().isObject()
                || !entry.getClassBody().getStatements().stream().map(node -> ((Tree.Declaration) node).getDeclarationModel().getName())
                        .toList().equals(List.of("key", "item", "pair", "coalesced", "equals", "hash", "string")))
            throw new IOException("Unexpected checked Entry shape");
        verifyEntryBody(entry);
        var aliasUnit = SelectedArrayRuntimeProduct.unit(selection, LANGUAGE + ALIAS.path()).unit().compilationUnit();
        var alias = (Tree.TypeAliasDeclaration) aliasUnit.getDeclarations().getFirst();
        var expanded = alias.getDeclarationModel().getType().resolveAliases();
        verifyAlias(expanded, alias);
        sources.put("ceylon/language/Entry.java", ENTRY_SOURCE.formatted(CheckedEmissionRuntimeProduct.checkedTypeMetadata(model)));
        var applicable = (Tree.InterfaceDefinition) SelectedArrayRuntimeProduct.unit(selection, LANGUAGE + APPLICABLE.path())
                .unit().compilationUnit().getDeclarations().getFirst();
        var face = applicable.getDeclarationModel();
        var parameters = face.getTypeParameters();
        var members = applicable.getInterfaceBody().getStatements();
        if (!face.isSealed() || parameters.size() != 2
                || !parameters.getFirst().isCovariant() || !parameters.getFirst().getDefaultTypeArgument().isAnything()
                || !parameters.getLast().isContravariant() || !parameters.getLast().getDefaultTypeArgument().isNothing()
                || !parameters.getLast().getSatisfiedTypes().getFirst().isExactly(unit.getSequentialType(unit.getAnythingType()))
                || face.getSatisfiedTypes().getFirst().getDeclaration() != unit.getCallableDeclaration()
                || members.size() != 2 || !(members.getFirst() instanceof Tree.MethodDeclaration apply)
                || !(members.getLast() instanceof Tree.MethodDeclaration named)
                || !apply.getDeclarationModel().getName().equals("apply") || !named.getDeclarationModel().getName().equals("namedApply")
                || !apply.getDeclarationModel().getFirstParameterList().getParameters().getFirst().isSequenced()
                || named.getDeclarationModel().getFirstParameterList().getParameters().getFirst().isSequenced())
            throw new IOException("Unexpected checked Applicable shape");
        var positional = apply.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getType();
        var arguments = named.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getType();
        var entryType = unit.getEntryType(unit.getStringType(), unit.getAnythingType());
        if (!positional.isExactly(unit.getSequentialType(unit.getAnythingType()))
                || !arguments.isExactly(unit.getIterableDeclaration().appliedType(null, List.of(entryType, unit.getNullType())))
                || !apply.getDeclarationModel().getType().isExactly(parameters.getFirst().getType())
                || !named.getDeclarationModel().getType().isExactly(parameters.getFirst().getType())
                || !face.getSatisfiedTypes().getFirst().getTypeArgumentList().stream()
                    .map(Type::getDeclaration).toList().equals(parameters))
            throw new IOException("Invalid checked Applicable carriers");
        sources.put(META_MODEL + "Applicable.java", APPLICABLE_SOURCE.formatted(
                CheckedEmissionRuntimeProduct.checkedTypeMetadata(face)));
        var print = SelectedArrayRuntimeProduct.unit(selection, LANGUAGE + PRINT.path()).unit().compilationUnit();
        var helper = print.getDeclarations().stream().filter(Tree.MethodDeclaration.class::isInstance)
                .map(Tree.MethodDeclaration.class::cast).filter(node -> node.getDeclarationModel().getName().equals(PRINT.name())).findFirst().orElseThrow();
        if (!(helper.getSpecifierExpression().getExpression().getTerm() instanceof Tree.DefaultOp fallback)
                || !(fallback.getLeftTerm() instanceof Tree.QualifiedMemberExpression lookup)
                || !(lookup.getMemberOperator() instanceof Tree.SafeMemberOp)
                || !(fallback.getRightTerm() instanceof Tree.StringLiteral text))
            throw new IOException("Unexpected original stringify body");
        sources.put("ceylon/language/stringify_.java", """
                package ceylon.language;

                final class stringify_ {
                    static java.lang.String stringify(java.lang.Object value) {
                        if (value == null) return %s;
                        if (value instanceof Integer integer) return Integer.toString(integer.longValue());
                        return value.toString();
                    }
                }
                """.formatted(JavaEmitter.quote(text.getText())));
        return sources;
    }

    private static void verifyEntryBody(Tree.ClassDefinition entry) throws IOException {
        var model = entry.getDeclarationModel();
        var unit = entry.getUnit();
        var statements = entry.getClassBody().getStatements();
        var key = (Tree.AttributeDeclaration) statements.get(0);
        var item = (Tree.AttributeDeclaration) statements.get(1);
        var pair = (Tree.AttributeDeclaration) statements.get(2);
        var coalesced = (Tree.AttributeDeclaration) statements.get(3);
        var equals = (Tree.MethodDefinition) statements.get(4);
        var hash = (Tree.AttributeDeclaration) statements.get(5);
        var string = (Tree.AttributeDeclaration) statements.get(6);
        var formals = model.getParameterList().getParameters();
        if (formals.size() != 2 || formals.getFirst().getModel() != key.getDeclarationModel()
                || formals.getLast().getModel() != item.getDeclarationModel()
                || !(pair.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.Tuple tuple)
                || !pair.getDeclarationModel().getType().isExactly(unit.getTupleType(
                        List.of(key.getDeclarationModel().getType(), item.getDeclarationModel().getType()), null, -1)))
            throw new IOException("Unexpected original Entry fields or pair");
        var operands = tuple.getSequencedArgument().getPositionalArguments();
        if (operands.size() != 2 || !field(operands.getFirst(), key) || !field(operands.getLast(), item)
                || !(coalesced.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.IfExpression condition)
                || !(condition.getIfClause().getExpression().getTerm() instanceof Tree.EntryOp)
                || !(condition.getElseClause().getExpression().getTerm() instanceof Tree.BaseMemberExpression absent)
                || absent.getDeclaration() != unit.getNullValueDeclaration()
                || !(equals.getBlock().getStatements().getFirst() instanceof Tree.IfStatement equality)
                || !(equality.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.IsCondition witness)
                || witness.getType().getTypeModel().getDeclaration() != model
                || !(hash.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.SumOp)
                || !(string.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.StringTemplate template)
                || template.getExpressions().size() != 2
                || !(template.getExpressions().getLast().getTerm() instanceof Tree.InvocationExpression stringify)
                || !(stringify.getPrimary() instanceof Tree.BaseMemberExpression helper)
                || !helper.getDeclaration().getQualifiedNameString().equals("ceylon.language::stringify"))
            throw new IOException("Unexpected original Entry computation");
    }

    private static boolean field(Tree.PositionalArgument argument, Tree.AttributeDeclaration field) {
        return argument instanceof Tree.ListedArgument listed
                && listed.getExpression().getTerm() instanceof Tree.BaseMemberExpression reference
                && reference.getDeclaration() == field.getDeclarationModel();
    }

    private static void verifyAlias(Type expanded, Tree.TypeAliasDeclaration alias)
            throws IOException {
        var unit = alias.getUnit();
        var arguments = expanded.getTypeArgumentList();
        if (expanded.getDeclaration() != unit.getTupleDeclaration() || arguments.size() != 3)
            throw new IOException("Unexpected TypeArgument expansion");
        var rest = arguments.getLast();
        if (!arguments.get(1).getDeclaration().getQualifiedNameString().equals("ceylon.language.meta.model::Type")
                || rest.getDeclaration() != unit.getTupleDeclaration()
                || !rest.getTypeArgumentList().get(1).getDeclaration().getQualifiedNameString().equals("ceylon.language.meta.declaration::Variance")
                || !rest.getTypeArgumentList().getLast().isEmpty())
            throw new IOException("Unexpected checked TypeArgument order");
    }

    private static Tree.ClassDefinition checkedClass(VerifiedLanguageSourceSet.Result selection, Input input) {
        return (Tree.ClassDefinition) SelectedArrayRuntimeProduct.unit(selection, LANGUAGE + input.path())
                .unit().compilationUnit().getDeclarations().getFirst();
    }

    static String reify(String source, String owner, String end) {
        var marker = end + "\n    private " + owner;
        var replacement = end.replace(" {", ", org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType {")
                + "\n    public " + DESCRIPTOR + " $getType$() { return " + DESCRIPTOR + ".klass(" + owner + ".class); }\n\n    private " + owner;
        return replace(source, marker, replacement);
    }

    static String descriptor(String source, boolean mixed) {
        if (mixed) {
            var from = source.indexOf("    public static TypeDescriptor union(TypeDescriptor... members) {");
            var to = source.indexOf("\n    }", from);
            if (from < 0 || to < 0) throw new IllegalStateException("Missing nominal union factory");
            source = source.substring(0, from) + """
                        public static TypeDescriptor union(TypeDescriptor... members) {
                            var alternatives = new java.util.LinkedHashSet<TypeDescriptor>();
                            for (var member : members) member.tupleAlternatives(alternatives);
                            return normalizedUnion(alternatives);
                        }""" + source.substring(to + "\n    }".length());
        }
        source = source.replace("owner == null ? components.containsAll(type.components)",
                "owner == null ? components.size() == type.components.size() && components.containsAll(type.components)");
        source = replace(source, "    public java.lang.Class<?> getKlass()", """
                    public static TypeDescriptor tupleUnion(TypeDescriptor left, TypeDescriptor right) {
                        var members = new java.util.LinkedHashSet<TypeDescriptor>();
                        left.tupleAlternatives(members);
                        right.tupleAlternatives(members);
                        if (members.isEmpty()) return NothingType;
                        if (members.size() == 1) return members.iterator().next();
                        return new TypeDescriptor(null, List.copyOf(members));
                    }

                """ + (mixed ? """
                    public static TypeDescriptor nothing() { return NothingType; }

                    public TypeDescriptor $withoutNull$() { return withoutNull(); }

                    public TypeDescriptor $withNullDefault$(TypeDescriptor fallback) {
                        if (java.util.Objects.requireNonNull(fallback).containsNull())
                            throw new IllegalArgumentException("Default descriptor must satisfy Object");
                        return tupleUnion(withoutNull(), fallback);
                    }

                    public TypeDescriptor $spreadUnion$(TypeDescriptor other) {
                        return tupleUnion(this, java.util.Objects.requireNonNull(other));
                    }

                    private static TypeDescriptor normalizedUnion(java.util.Set<TypeDescriptor> members) {
                        if (members.isEmpty()) return NothingType;
                        if (members.size() == 1) return members.iterator().next();
                        return new TypeDescriptor(null, List.copyOf(members));
                    }

                """ : "") + """
                    public TypeDescriptor withoutNull() {
                        var members = new java.util.LinkedHashSet<TypeDescriptor>();
                        tupleAlternatives(members);
                        members.remove(klass(Null.class));
                        if (members.isEmpty()) return NothingType;
                        if (members.size() == 1) return members.iterator().next();
                        return new TypeDescriptor(null, List.copyOf(members));
                    }

                    private void tupleAlternatives(java.util.Set<TypeDescriptor> members) {
                        if (owner != null) members.add(this);
                        else if (this != NothingType) components.forEach(member -> member.tupleAlternatives(members));
                    }

                    public java.lang.Class<?> getKlass()""");
        source = replace(source, "            this.klass = klass;\n        }", """
                            this.klass = klass;
                        }

                        public TypeDescriptor getTupleRest() {
                            if (klass != ceylon.language.Tuple.class) throw new IllegalArgumentException("Expected Tuple descriptor");
                            return typeArguments[2];
                        }

                        public TypeDescriptor getSequenceElement() {
                            if (klass == ceylon.language.Empty.class) return NothingType;
                            if (klass != ceylon.language.Tuple.class) throw new IllegalArgumentException("Expected Tuple or Empty descriptor");
                            return typeArguments[0];
                        }""");
        return source;
    }

    static byte[] tuple(byte[] base, byte[] pinned) {
        var original = new String(pinned, StandardCharsets.UTF_8).lines().toList();
        var projection = new String(base, StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replace("import java.lang.ref.SoftReference;", "import java.lang.ref.SoftReference;\nimport java.util.Arrays;")
                .replace("    private final java.lang.Object[] array;",
                        "    @Ignore private final TypeDescriptor $reifiedElement;\n    private final java.lang.Object[] array;")
                .replace("/** Bounded projection of the native Tuple with one payload and the canonical empty tail. */",
                        "/** Native Tuple projection for the selected registered two-element shapes. */");
        projection = between(projection, "    public Tuple(", "    @Override\n    @TypeInfo(\"First\")",
                select(original, 117, 144)
                        .replace("(Element[])", "").replace("Sequential<? extends Element> rest,", "Sequential<?> rest,")
                        + select(original, 149, 242).replace("Sequential<? extends Element> rest) {\n        if (rest instanceof Tuple)",
                                "Sequential<?> rest) {\n        if (rest instanceof Tuple)")
                                .replace("private static <Element> Sequential<? extends Element>", "private static Sequential<?>")
                                .replace("Tuple<? extends Element,? extends Element,? extends Sequential<? extends Element>> other",
                                        "Tuple<?,?,?> other")
                                .replace("(Tuple<? extends Element,? extends Element,? extends Sequential<? extends Element>>) rest;",
                                        "(Tuple<?,?,?>) rest;")
                                .replace("Sequential<? extends Element> rest) {\n        this(", "Sequential<?> rest) {\n        this(")
                        + "\n");
        projection = between(projection, "    @Override\n    @TypeInfo(\"Rest\")", "    @Override\n    @TypeInfo(\"ceylon.language::Integer\")",
                select(original, 257, 275) + "\n");
        projection = between(projection, "    private TypeDescriptor computeType()", "    @Ignore\n    private class TupleIterator", """
                    private TypeDescriptor computeType() {
                        TypeDescriptor restType = rest == empty_.get_() ? TypeDescriptor.klass(Empty.class) : valueType(rest);
                        TypeDescriptor elementType = ((TypeDescriptor.Class) restType).getSequenceElement();
                        for (int i = array.length - 1; i >= 0; i--) {
                            TypeDescriptor elemType = valueType(array[i]);
                            elementType = TypeDescriptor.tupleUnion(elementType, elemType);
                            restType = TypeDescriptor.klass(Tuple.class, elementType, elemType, restType);
                        }
                        return restType;
                    }

                    @Ignore
                    public static Tuple<?, ?, ?> pair(TypeDescriptor first, TypeDescriptor second,
                                                      java.lang.Object head, java.lang.Object tail) {
                        return instance(TypeDescriptor.tupleUnion(first, second), new java.lang.Object[]{head, tail});
                    }

                    @Ignore
                    public static TypeDescriptor closedTypeDescriptor(boolean bottom) {
                        return TypeDescriptor.klass(ceylon.language.meta.model.Type.class,
                                bottom ? TypeDescriptor.NothingType : TypeDescriptor.klass(Anything.class));
                    }

                    static TypeDescriptor valueType(java.lang.Object value) {
                        if (value == null) return TypeDescriptor.klass(Null.class);
                        if (value instanceof ReifiedType reified) return reified.$getType$();
                        return TypeDescriptor.klass(value.getClass());
                    }

                """);
        return projection.getBytes(StandardCharsets.UTF_8);
    }

    private static String between(String text, String start, String end, String inserted) {
        int first = text.indexOf(start);
        int last = text.indexOf(end, first);
        if (first < 0 || last < 0) throw new IllegalStateException("Missing source boundary " + start);
        return text.substring(0, first) + inserted + text.substring(last);
    }

    private static String replace(String text, String before, String after) {
        if (text.indexOf(before) < 0 || text.indexOf(before) != text.lastIndexOf(before))
            throw new IllegalStateException("Missing or ambiguous source boundary " + before);
        return text.replace(before, after);
    }

    private static String select(List<String> lines, int first, int last) {
        return String.join("\n", lines.subList(first - 1, last)) + "\n";
    }

    static void record(Path classes, VerifiedLanguageSourceSet.Result checked, byte[] rawTuple) throws IOException {
        var rows = new StringBuilder("kind\tsource\tsha256\tdeclaration\tline\tcarrier\n");
        for (var input : List.of(ENTRY, APPLICABLE, VARIANCE, ALIAS)) {
            var source = LANGUAGE + input.path();
            var unit = SelectedArrayRuntimeProduct.unit(checked, source);
            var branches = unit.declarations().stream().filter(branch -> branch.disposition().name().equals("CEYLON")).toList();
            if (branches.size() != input.rows()) throw new IOException("Unexpected checked row count for " + source);
            for (var branch : branches) {
                var carrier = input.equals(ALIAS) ? "ceylon.language.Tuple<ceylon.language.meta.model.Type<>|ceylon.language.meta.declaration.Variance,Type<>,[Variance]>"
                        : input.name();
                rows.append(String.join("\t", "checked", source, input.digest(), branch.name(), java.lang.Integer.toString(branch.line()), carrier)).append('\n');
            }
        }
        var metamodel = ClassFile.of().parse(classes.resolve(META + ".class"));
        for (var method : METHODS) {
            var binary = metamodel.methods().stream().filter(model -> model.methodName().equalsString(method.name())).findFirst().orElseThrow();
            rows.append(String.join("\t", "native", TypeMetamodelProduct.METAMODEL, method.digest(), method.name(),
                    method.first() + "–" + method.last(), binary.methodType().stringValue())).append('\n');
            if (method.name().equals("collectArguments") && !binary.flags().has(java.lang.reflect.AccessFlag.PRIVATE))
                throw new IOException("Original named argument collector must remain private");
        }
        rows.append("checked-helper\t").append(LANGUAGE).append(PRINT.path()).append('\t').append(PRINT.digest())
                .append("\tstringify\t47\tceylon.language.stringify_.stringify\n");
        rows.append("native-tuple\t").append(TUPLE).append('\t').append(TUPLE_SHA)
                .append("\tinitializer, flattening, factory, suffix, read, cursor, descriptor fold\t117–273;293–302;568–578\tceylon.language.Tuple\n");
        Files.writeString(classes.resolve(RECORD), rows);
        recordEdges(classes);
        recordSources(classes, checked, rawTuple);
    }

    private record Edge(String owner, String method, String target, String slot) {}

    private static void recordEdges(Path classes) throws IOException {
        var edges = List.of(
                new Edge(META, "collectArguments", "ceylon/language/Iterable", "iterator"),
                new Edge(META, "collectArguments", "ceylon/language/Iterator", "next"),
                new Edge(META, "collectArguments", "ceylon/language/finished_", "get_"),
                new Edge(META, "collectArguments", ENTRY_OWNER, "getKey"),
                new Edge(META, "collectArguments", ENTRY_OWNER, "getItem"),
                new Edge(META, "collectArguments", "ceylon/language/String", "toString"),
                new Edge(META, "collectArguments", "java/util/HashMap", "<init>"),
                new Edge(META, "collectArguments", "java/util/Map", "put"),
                new Edge(META, "getModelVariance", META, "newModelError"),
                new Edge(META, "modelVarianceToMetaModel", META, "getModelVariance"),
                new Edge(META, "modelVarianceToMetaModel", META_DECLARATION + "invariant_", "get_"),
                new Edge(META, "modelVarianceToMetaModel", META_DECLARATION + "covariant_", "get_"),
                new Edge(META, "modelVarianceToMetaModel", META_DECLARATION + "contravariant_", "get_"),
                new Edge(APPLICABLE_OWNER, "apply", APPLICABLE_OWNER, "apply"),
                new Edge(APPLICABLE_OWNER, "apply", "ceylon/language/empty_", "get_"),
                new Edge(ENTRY_OWNER, "getPair", TUPLE_OWNER, "instance"),
                new Edge(ENTRY_OWNER, "getString", "ceylon/language/stringify_", "stringify"),
                new Edge("ceylon/language/stringify_", "stringify", "ceylon/language/Integer", "toString"),
                new Edge(TUPLE_OWNER, "getRest", "java/util/Arrays", "copyOfRange"),
                new Edge(TUPLE_OWNER, "pair", TUPLE_OWNER, "instance"));
        var text = new StringBuilder("owner\tmethod\tdescriptor\ttarget\tslot\ttarget_descriptor\n");
        for (var edge : edges) {
            var output = ClassFile.of().parse(classes.resolve(edge.owner() + ".class"));
            boolean found = false;
            for (var method : output.methods()) if (method.methodName().equalsString(edge.method())) {
                var matches = method.code().stream().flatMap(code -> code.elementStream())
                        .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                        .filter(call -> call.owner().asInternalName().equals(edge.target()) && call.name().equalsString(edge.slot()))
                        .toList();
                for (var call : matches) {
                    found = true;
                    text.append(String.join("\t", edge.owner(), edge.method(), method.methodType().stringValue(),
                            edge.target(), edge.slot(), call.type().stringValue())).append('\n');
                }
            }
            if (!found) throw new IOException("Unlinked Entry, Tuple or metamodel edge " + edge);
        }
        Files.writeString(classes.resolve(RECORDS + "checked-entry-tuple-edges.tsv"), text);
    }

    private static void recordSources(Path classes, VerifiedLanguageSourceSet.Result selection, byte[] rawTuple) throws IOException {
        var owners = new TreeMap<>(Map.ofEntries(
                Map.entry(ENTRY_OWNER, LANGUAGE + ENTRY.path()),
                Map.entry(APPLICABLE_OWNER, LANGUAGE + APPLICABLE.path()),
                Map.entry(TUPLE_OWNER, TUPLE),
                Map.entry(TUPLE_OWNER + "$TupleIterator", TUPLE),
                Map.entry(META, TypeMetamodelProduct.METAMODEL),
                Map.entry(META + "$1", TypeMetamodelProduct.METAMODEL),
                Map.entry("ceylon/language/stringify_", LANGUAGE + PRINT.path())));
        for (var owner : List.of("Variance", "invariant_", "covariant_", "contravariant_")) {
            owners.put(META_DECLARATION + owner, LANGUAGE + VARIANCE.path());
            if (!owner.equals("Variance")) owners.put(META_DECLARATION + owner + "$$holder", LANGUAGE + VARIANCE.path());
        }
        var text = new StringBuilder("source\tsha256\tentry\tclass_sha256\n");
        for (var entry : owners.entrySet()) {
            var path = entry.getKey() + ".class";
            var src = entry.getValue();
            var digest = src.equals(TypeMetamodelProduct.METAMODEL) ? TypeMetamodelProduct.METAMODEL_SHA
                    : selection.sourceDigests().get(src);
            var bytes = Files.readAllBytes(classes.resolve(path));
            if (digest == null || !ClassFile.of().parse(bytes).thisClass().asInternalName().equals(entry.getKey()))
                throw new IOException("Unreconciled Entry, Tuple or metamodel source " + src);
            text.append(String.join("\t", src, digest, path, NativeNumbers.digest(bytes))).append('\n');
        }
        Files.writeString(classes.resolve(RECORDS + "checked-entry-tuple-sources.tsv"), text);
        var lines = new String(rawTuple, StandardCharsets.UTF_8).lines().toList();
        var spans = new StringBuilder("source\tlines\tspan_sha256\tselection\n");
        tupleSpan(spans, lines, 117, 144, "Original ownership and empty check; Object[] wildcard projection");
        tupleSpan(spans, lines, 149, 242, "Original initializer and flattening factories; Sequential wildcard projection");
        tupleSpan(spans, lines, 257, 275, "Original rest and reified suffix");
        tupleSpan(spans, lines, 293, 302, "Previously selected indexed read");
        tupleSpan(spans, lines, 568, 578, "Adapted right-to-left fold using precise value descriptors");
        tupleSpan(spans, lines, 623, 649, "Previously selected Tuple cursor");
        Files.writeString(classes.resolve(RECORDS + "checked-entry-tuple-spans.tsv"), spans);
    }

    private static void tupleSpan(StringBuilder result, List<String> lines, int start, int end, String detail) {
        result.append(String.join("\t", TUPLE, start + "–" + end,
                NativeNumbers.digest(select(lines, start, end).getBytes(StandardCharsets.UTF_8)), detail)).append('\n');
    }

    private static final String ENTRY_SOURCE = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.metadata.*;
            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            %s
            @FinalAnnotation$annotation$
            @Annotations(@org.eclipse.ceylon.compiler.java.metadata.Annotation("serializable"))
            public final class Entry<Key, Item> implements ReifiedType, java.io.Serializable {
                private static final long serialVersionUID = 1L;
                private final TypeDescriptor keyType;
                private final TypeDescriptor itemType;
                private final Key key;
                private final Item item;

                public Entry(@Ignore TypeDescriptor keyType, @Ignore TypeDescriptor itemType,
                             @Name("key") @TypeInfo("Key") Key key, @Name("item") @TypeInfo("Item") Item item) {
                    this.keyType = java.util.Objects.requireNonNull(keyType);
                    this.itemType = java.util.Objects.requireNonNull(itemType);
                    this.key = java.util.Objects.requireNonNull(key);
                    this.item = item;
                }

                @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Entry.class, keyType, itemType); }
                @TypeInfo("Key") public Key getKey() { return key; }
                @TypeInfo("Item") public Item getItem() { return item; }

                @TypeInfo("[Key,Item]")
                public Tuple<?, ?, ?> getPair() {
                    return Tuple.instance(TypeDescriptor.tupleUnion(keyType, itemType), new java.lang.Object[]{key, item});
                }

                @TypeInfo("ceylon.language::Entry<Key,Item&ceylon.language::Object>|ceylon.language::Null")
                public Entry<Key, Item> getCoalesced() {
                    return item == null ? null : new Entry<>(keyType, itemType.withoutNull(), key, item);
                }

                @Override
                public boolean equals(java.lang.Object that) {
                    if (!(that instanceof Entry<?, ?> other) || !key.equals(other.key)) return false;
                    if (item != null && other.item != null) return item.equals(other.item);
                    return item == null && other.item == null;
                }

                @TypeInfo("ceylon.language::Integer")
                public long getHash() { return (31L + key.hashCode()) * 31 + (item == null ? 0 : item.hashCode()); }
                @Override public int hashCode() { return (int) getHash(); }

                @TypeInfo("ceylon.language::String")
                public java.lang.String getString() {
                    return stringify_.stringify(key) + "->" + stringify_.stringify(item);
                }
                @Override public java.lang.String toString() { return getString(); }
            }
            """;

    private static final String APPLICABLE_SOURCE = """
            package ceylon.language.meta.model;

            import ceylon.language.Callable;
            import ceylon.language.Entry;
            import ceylon.language.Iterable;
            import ceylon.language.Sequential;
            import ceylon.language.empty_;
            import org.eclipse.ceylon.compiler.java.metadata.*;

            %s
            public interface Applicable<Type, Arguments extends Sequential<?>> extends Callable<Type> {
                @TypeInfo("Type")
                Type apply(@Name("arguments") @Sequenced @TypeInfo("ceylon.language::Sequential<ceylon.language::Anything>")
                           Sequential<? extends java.lang.Object> arguments);

                @Ignore
                default Type apply() { return apply(empty_.get_()); }

                @TypeInfo("Type")
                Type namedApply(@Name("arguments") @TypeInfo("ceylon.language::Iterable<ceylon.language::Entry<ceylon.language::String,ceylon.language::Anything>,ceylon.language::Null>")
                        Iterable<? extends Entry<? extends ceylon.language.String, ? extends java.lang.Object>, ? extends java.lang.Object> arguments);
            }
            """;
}
