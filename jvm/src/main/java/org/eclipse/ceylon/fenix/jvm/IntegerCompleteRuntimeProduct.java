package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ParameterizedTypeTree;
import com.sun.source.tree.VariableTree;
import java.lang.classfile.MethodModel;
import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Adapts the complete pinned Integer in the selected mixed source set. */
final class IntegerCompleteRuntimeProduct {
    static final String BINDINGS = "mixed-complete-integer.tsv";
    private static final String STREAM = "Lceylon/language/Iterable;";
    private static final String EXTREMUM = "(" + "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;" + STREAM + ")Ljava/lang/Object;";
    private static final String AGGREGATE = "(" + STREAM + ")J";
    private static final String INTEGER_CHECKED = "language/src/ceylon/language/Integer.ceylon";
    private static final String ITERABLE_CHECKED = "language/src/ceylon/language/Iterable.ceylon";
    private static final String FORMAT = "ceylon/language/formatInteger_";
    private static final String CHARACTER = "Lceylon/language/Character;";
    private static final String STRING = "Ljava/lang/String;";
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String FOLLOW = "(" + DESCRIPTOR.repeat(2) + "Ljava/lang/Object;)Lceylon/language/Iterable;";
    static final String FULL_FORMAT = "(JJ" + CHARACTER + ")" + STRING;
    private static final Map<String, String> AGGREGATES = Map.of("sum", AGGREGATE, "product", AGGREGATE, "min", EXTREMUM, "max", EXTREMUM);
    private static final Map<String, String> FORMAT_SLOTS = Map.of(
            "format$radix(J)J", "formatInteger$radix(J)J",
            "format$groupingSeparator(JJ)" + CHARACTER, "formatInteger$groupingSeparator(JJ)" + CHARACTER,
            "format(J)" + STRING, "formatInteger(J)" + STRING,
            "format(JJ)" + STRING, "formatInteger(JJ)" + STRING,
            "format" + FULL_FORMAT, "formatInteger" + FULL_FORMAT);
    private static final Set<String> FENIX_SLOTS = Set.of(
            "$integer()Z", "$long()J", "$double()D", "getString()" + STRING,
            "compare(JJLjava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;");

    private IntegerCompleteRuntimeProduct() {}

    static boolean aggregate(Declaration declaration, Unit unit) {
        return declaration != null && AGGREGATES.containsKey(declaration.getName())
                && declaration == unit.getIntegerDeclaration().getDirectMember(declaration.getName(), null, false);
    }

    static Tree.StaticMemberOrTypeExpression aggregate(Tree.Term term) {
        if (!(term instanceof Tree.QualifiedMemberExpression member)
                || !(member.getPrimary() instanceof Tree.BaseTypeExpression owner)
                || owner.getDeclaration() != member.getUnit().getIntegerDeclaration()
                || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !aggregate(member.getDeclaration(), member.getUnit())) return null;
        return member;
    }

    static String source(byte[] original, byte[] scalar) {
        var source = new String(original, StandardCharsets.UTF_8).replace("\r\n", "\n");
        var helpers = new String(scalar, StandardCharsets.UTF_8);
        var start = helpers.indexOf("    public static <T> T compare(");
        var end = helpers.indexOf("\n    }", start);
        if (start < 0 || end < 0) throw new IllegalStateException("Missing Integer scalar comparison source");
        source = replace(source, "package ceylon.language;", """
                package ceylon.language;

                import org.eclipse.ceylon.fenix.runtime.NumericValue;""");
        source = replace(source, "implements Integral<Integer>", "implements NumericValue, Integral<Integer>");
        source = replace(source, "return equals(value, that);",
                "return (that instanceof Integer || that instanceof Float) && equals(value, that);");
        var equalityEnd = "\n        else {\n            return false;\n        }\n    }\n\n    @Override @Transient\n    public int hashCode()";
        var privateEquality = """

                        else if (that instanceof NumericValue numeric) {
                            if (numeric.$integer()) return value == numeric.$long();
                            return value > -TWO_FIFTY_THREE && value < TWO_FIFTY_THREE && value == numeric.$double();
                        }""";
        source = replace(source, equalityEnd, privateEquality + equalityEnd);
        return source.substring(0, source.lastIndexOf('}')) + """
                    @Ignore
                    public boolean $integer() { return true; }

                    @Ignore
                    public long $long() { return value; }

                    @Ignore
                    public double $double() { return value; }

                    @Override @Ignore
                    public java.lang.String getString() { return toString(); }

                """ + helpers.substring(start, end + "\n    }".length()) + "\n}\n";
    }

    static String bindings(Path rawSource, Path classes, VerifiedLanguageSourceSet.Result selection) throws IOException {
        var raw = Files.readAllBytes(rawSource);
        var nativeDigest = NativeNumbers.digest(raw);
        var nativeSource = new String(raw, StandardCharsets.UTF_8);
        var nativeFields = new LinkedHashMap<String, String>();
        var nativeSlots = IsolatedJavac.parse(List.of(rawSource), (unit, positions) -> {
            var owner = (ClassTree) unit.getTypeDecls().getFirst();
            var slots = new LinkedHashMap<String, String>();
            for (var member : owner.getMembers()) {
                int start = Math.toIntExact(positions.getStartPosition(unit, member));
                int end = Math.toIntExact(positions.getEndPosition(unit, member));
                long line = unit.getLineMap().getLineNumber(start);
                var source = nativeSource.substring(start, end);
                var origin = line + " " + NativeNumbers.digest(source.getBytes(StandardCharsets.UTF_8));
                if (member instanceof MethodTree method) {
                    var slot = method.getName() + method.getParameters().stream().map(p -> descriptor(p.getType()))
                            .collect(Collectors.joining("", "(", ")")) + descriptor(method.getReturnType());
                    if (slots.put(slot, origin) != null) throw new IllegalStateException("Duplicate original Integer slot " + slot);
                } else if (member instanceof VariableTree field) {
                    var slot = field.getName() + ":" + descriptor(field.getType());
                    if (nativeFields.put(slot, origin) != null) throw new IllegalStateException("Duplicate original Integer field " + slot);
                } else throw new IllegalStateException("Unexpected original Integer member " + member.getKind());
            }
            return slots;
        }).getFirst();
        var model = ClassFile.of().parse(classes.resolve("ceylon/language/Integer.class"));
        var emitted = model.methods().stream().collect(Collectors.toMap(
                method -> method.methodName().stringValue() + method.methodType().stringValue(), method -> method));
        var rows = new StringBuilder("kind\tsource\tsha256\tspan-and-digest\towner\tslot\ttarget\n");
        var fields = model.fields().stream().map(field -> field.fieldName().stringValue() + ":" + field.fieldType().stringValue())
                .collect(Collectors.toSet());
        if (!fields.equals(nativeFields.keySet())) throw new IOException("Incorrect native Integer fields " + fields);
        nativeFields.forEach((slot, origin) -> row(rows, "native-field", IntegerParserRuntimeProduct.NATIVE, nativeDigest,
                origin, LanguageRuntime.INTEGER, slot, ""));
        for (var nativeSlot : nativeSlots.entrySet()) {
            var slot = nativeSlot.getKey();
            var method = emitted.remove(slot);
            if (method == null) throw new IOException("Missing original Integer slot " + slot);
            var target = FORMAT_SLOTS.get(slot);
            if (target != null && calls(method, FORMAT, target) != 1)
                throw new IOException("Incorrect original Integer formatting edge " + slot);
            if (slot.startsWith("$ceylon$") && calls(method, "org/eclipse/ceylon/compiler/java/Util",
                    "makeUnimplementedMixinAccessException()Ljava/lang/RuntimeException;") != 1)
                throw new IOException("Incorrect original Integer companion edge " + slot);
            boolean equality = slot.startsWith("equals(");
            row(rows, equality ? "adapted-native" : "native", IntegerParserRuntimeProduct.NATIVE, nativeDigest,
                    nativeSlot.getValue(), LanguageRuntime.INTEGER, slot, target == null ? "" : FORMAT + "." + target);
        }
        for (var entry : emitted.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            var slot = entry.getKey();
            var flags = entry.getValue().flags();
            var kind = FENIX_SLOTS.contains(slot) ? "Fenix" : flags.has(AccessFlag.SYNTHETIC)
                    && flags.has(AccessFlag.BRIDGE) ? "javac-bridge" : slot.equals("<clinit>()V") ? "javac-initializer" : null;
            if (kind == null) throw new IOException("Unexpected complete Integer slot " + slot);
            if (kind.equals("javac-bridge")) {
                var methodName = entry.getValue().methodName().stringValue();
                var owner = model.thisClass().asInternalName();
                if (entry.getValue().code().stream().flatMap(code -> code.elementStream()).noneMatch(instruction ->
                        instruction instanceof InvokeInstruction call && call.owner().asInternalName().equals(owner)
                                && call.name().equalsString(methodName)))
                    throw new IOException("Bridge does not dispatch to native Integer: " + slot);
            }
            row(rows, kind, "", "", "", LanguageRuntime.INTEGER, slot, "");
        }
        if (!emitted.keySet().containsAll(FENIX_SLOTS)) throw new IOException("Missing Fenix Integer slots");
        verifyAggregates(rows, model, selection);
        var holder = ClassFile.of().parse(classes.resolve(FORMAT + ".class"));
        for (var slot : FORMAT_SLOTS.values().stream().sorted().toList()) {
            var checkedMethod = holder.methods().stream()
                    .filter(method -> (method.methodName().stringValue() + method.methodType().stringValue()).equals(slot))
                    .findFirst().orElseThrow(() -> new IOException("Missing checked Integer formatter slot " + slot));
            if (slot.equals("formatInteger" + FULL_FORMAT)
                    && (calls(checkedMethod, "ceylon/language/Iterable", "follow" + FOLLOW) != 3
                    || calls(checkedMethod, "ceylon/language/String", "<init>(Lceylon/language/Iterable;)V") != 1))
                throw new IOException("Incorrect checked Integer formatter stream links");
            row(rows, "checked", IntegerFormatRuntimeProduct.SOURCE, IntegerFormatRuntimeProduct.SHA, "",
                    IntegerFormatRuntimeProduct.OWNER, slot, "");
        }
        var iterable = ClassFile.of().parse(classes.resolve("ceylon/language/Iterable.class"));
        if (iterable.methods().stream().noneMatch(method -> method.methodName().equalsString("follow")
                && method.methodType().equalsString(FOLLOW) && method.code().isPresent()))
            throw new IOException("Missing checked Iterable.follow default");
        row(rows, "checked", ITERABLE_CHECKED, selection.sourceDigests().get(ITERABLE_CHECKED), "1412",
                LanguageRuntime.ITERABLE, "follow" + FOLLOW, "ceylon.language.Follow");
        return rows.toString();
    }

    private static void verifyAggregates(StringBuilder rows, java.lang.classfile.ClassModel model,
            VerifiedLanguageSourceSet.Result selection) throws IOException {
        var checked = SelectedArrayRuntimeProduct.unit(selection, INTEGER_CHECKED).unit().compilationUnit();
        var unit = checked.getUnit();
        var syntax = (Tree.ClassDefinition) checked.getDeclarations().getFirst();
        for (var member : AGGREGATES.keySet().stream().sorted().toList()) {
            var declaration = (Function) unit.getIntegerDeclaration().getDirectMember(member, null, false);
            var definition = syntax.getClassBody().getStatements().stream()
                    .filter(statement -> statement instanceof Tree.MethodDefinition method && method.getDeclarationModel() == declaration)
                    .map(Tree.MethodDefinition.class::cast).findFirst().orElseThrow();
            var slot = AGGREGATES.get(member);
            var sources = new LinkedHashMap<String, String>();
            sources.put("ceylon/language/Array", "toArray()Ljava/lang/Object;");
            sources.put("ceylon/language/List", "getFromFirst(J)Ljava/lang/Object;");
            sources.put("ceylon/language/Iterable", "iterator()Lceylon/language/Iterator;");
            sources.put("ceylon/language/Iterator", "next()Ljava/lang/Object;");
            sources.put("ceylon/language/finished_", "get_()Lceylon/language/Finished;");
            var extremum = slot.equals(EXTREMUM);
            if (extremum) {
                var absent = declaration.getTypeParameters().getFirst();
                var assertions = new java.util.ArrayList<Tree.IsCondition>();
                definition.visit(new Visitor() {
                    @Override public void visit(Tree.IsCondition condition) {
                        if (!condition.getNot() && condition.getType().getTypeModel().isExactly(absent.getType())
                                && condition.getVariable() instanceof Tree.Variable variable
                                && variable.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                                && read.getDeclaration() == unit.getNullValueDeclaration())
                            assertions.add(condition);
                        super.visit(condition);
                    }
                });
                if (assertions.size() != 1) throw new IOException("Missing checked Integer " + member + " absence assertion");
                row(rows, "checked-absence", INTEGER_CHECKED, selection.sourceDigests().get(INTEGER_CHECKED),
                        java.lang.Integer.toString(assertions.getFirst().getToken().getLine()),
                        LanguageRuntime.INTEGER, member + slot, "is Absent null");
                sources.put("java/lang/Math", member + "(JJ)J");
            }
            var bytecode = model.methods().stream().filter(method ->
                    method.methodName().equalsString(member) && method.methodType().equalsString(slot)).findFirst().orElseThrow();
            for (var edge : sources.entrySet()) {
                var count = calls(bytecode, edge.getKey(), edge.getValue());
                if (count == 0) throw new IOException("Missing original Integer " + member + " path to " + edge.getKey());
                row(rows, "native-edge", IntegerParserRuntimeProduct.NATIVE, "", "", LanguageRuntime.INTEGER,
                        member + slot, edge.getKey() + "." + edge.getValue() + " " + count);
            }
            if (extremum && calls(bytecode, "ceylon/language/Iterable", "getFromFirst(J)Ljava/lang/Object;") != 1)
                throw new IOException("Missing initial indexed Integer " + member + " element");
        }
    }

    private static long calls(MethodModel method, String owner, String target) {
        return method.code().stream().flatMap(code -> code.elementStream()).filter(instruction ->
                instruction instanceof InvokeInstruction call && call.owner().asInternalName().equals(owner)
                        && (call.name().stringValue() + call.type().stringValue()).equals(target)).count();
    }

    private static String descriptor(com.sun.source.tree.Tree tree) {
        if (tree == null) return "V";
        if (tree instanceof ParameterizedTypeTree parameterized) tree = parameterized.getType();
        return switch (tree.toString()) {
            case "long" -> "J";
            case "int" -> "I";
            case "double" -> "D";
            case "boolean" -> "Z";
            case "byte" -> "B";
            case "TypeDescriptor" -> DESCRIPTOR;
            case "java.lang.Object", "java.lang.String" -> "L" + tree.toString().replace('.', '/') + ";";
            case "Integer", "Float", "Character", "Comparison", "Iterable",
                    "Number$impl", "Invertible$impl", "Comparable$impl", "Integral$impl", "Enumerable$impl", "Binary$impl"
                    -> "Lceylon/language/" + tree + ";";
            default -> throw new IllegalStateException("Unexpected original Integer signature type " + tree);
        };
    }

    static void bindBranches(VerifiedLanguageSourceSet.Result selection,
            Map<VerifiedLanguageSourceSet.Branch, LanguageSelectionReport.Binding> bindings) {
        for (var source : List.of(IntegerFormatRuntimeProduct.SOURCE, ITERABLE_CHECKED, INTEGER_CHECKED)) {
            for (var branch : SelectedArrayRuntimeProduct.unit(selection, source).declarations()) {
                if (branch.name() == null) continue;
                var binding = switch (branch.name()) {
                    case "formatInteger" -> new LanguageSelectionReport.Binding(IntegerFormatRuntimeProduct.OWNER,
                            "formatInteger", FULL_FORMAT, "Checked original Integer formatter");
                    case "format" -> source.equals(INTEGER_CHECKED) ? new LanguageSelectionReport.Binding(LanguageRuntime.INTEGER,
                            "format", FULL_FORMAT, "Verified native forward to the checked formatter") : null;
                    case "follow" -> source.equals(ITERABLE_CHECKED) ? new LanguageSelectionReport.Binding(LanguageRuntime.ITERABLE,
                            "follow", FOLLOW, "Checked listed head and spread receiver") : null;
                    default -> source.equals(INTEGER_CHECKED) && AGGREGATES.containsKey(branch.name())
                            ? new LanguageSelectionReport.Binding(LanguageRuntime.INTEGER, branch.name(), AGGREGATES.get(branch.name()),
                                    "Exact native Integer aggregate with checked extremum absence condition") : null;
                };
                if (binding != null && branch.effectiveBackend() != VerifiedLanguageSourceSet.BackendSelection.OTHER)
                    bindings.put(branch, binding);
            }
        }
    }

    private static void row(StringBuilder rows, String... fields) {
        rows.append(String.join("\t", fields)).append('\n');
    }

    private static String replace(String source, String before, String after) {
        int start = source.indexOf(before);
        if (start < 0 || source.indexOf(before, start + before.length()) >= 0)
            throw new IllegalStateException("Unexpected pinned Integer source boundary: " + before);
        return source.substring(0, start) + after + source.substring(start + before.length());
    }
}
