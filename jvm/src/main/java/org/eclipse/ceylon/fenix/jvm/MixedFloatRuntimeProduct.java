package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.BackendSelection;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Records and verifies the complete Float and its links in the selected source-built artifact. */
final class MixedFloatRuntimeProduct {
    static final String BINDINGS = "mixed-complete-float.tsv";
    static final String FLOAT_SOURCE = "language/runtime/ceylon/language/Float.java";
    private static final String LANGUAGE_SOURCE = "language/src/ceylon/language/";
    private static final String OWNER = "ceylon/language/";
    private static final String FLOAT = OWNER + "Float";
    private static final String PARSER = OWNER + "parseFloatInternal_";
    private static final String PARSE_WRAPPER = OWNER + "parseFloat_";
    private static final String FORMATTER = OWNER + "formatFloat_";
    private static final String JAVA_STRING = "Ljava/lang/String;";
    private static final String UTIL = "org/eclipse/ceylon/compiler/java/Util";
    private static final Map<String, String> HELPERS = Map.of(
            "parseFloat_", "parseFloat", "parseFloatInternal_", "parseFloat", "parseFloatInternal_$State", "parseFloat",
            "formatFloat_", "formatFloat", "StringBuilder", "StringBuilder", "StringBuilder$Cursor", "StringBuilder",
            "CharacterSpan", "Span", "CharacterSpan$Cursor", "Span");

    private record Link(String caller, String target, String member, String descriptor) {}
    private static final List<Link> LINKS = List.of(
            new Link(FLOAT, OWNER + "Exception", "<init>", "(Lceylon/language/String;)V"),
            new Link(FLOAT, OWNER + "Iterable", "getFromFirst", "(J)Ljava/lang/Object;"),
            new Link(PARSER, OWNER + "String", "measure", "(" + JAVA_STRING + "JJ)" + JAVA_STRING),
            new Link(PARSER, UTIL, "throwableMessage", "(Ljava/lang/Throwable;)" + JAVA_STRING),
            new Link(FORMATTER, OWNER + "String", "repeat", "(" + JAVA_STRING + "J)" + JAVA_STRING),
            new Link(FORMATTER, OWNER + "String", "getReversed", "(" + JAVA_STRING + ")" + JAVA_STRING));

    static byte[] withBottomDescriptor(byte[] selected, byte[] historical) throws IOException {
        var source = new String(selected, StandardCharsets.UTF_8);
        var donor = new String(historical, StandardCharsets.UTF_8).replace("\r\n", "\n");
        var field = "    private static final TypeDescriptor NOTHING = new TypeDescriptor(null, List.of());\n";
        var factory = "    public static TypeDescriptor nothing() {\n        return NOTHING;\n    }\n\n";
        var owner = "    private final Class<?> owner;";
        var members = "        if (owner != null) throw new IllegalStateException(\"A nominal descriptor has no alternatives\");";
        if (!donor.contains(field) || !donor.contains(factory) || !source.contains(owner) || !source.contains(members))
            throw new IOException("Unexpected selected or historical TypeDescriptor source");
        return source.replace(owner, field + factory + owner)
                .replace("if (retained.size() == 1)", "if (retained.isEmpty()) return NOTHING;\n    if (retained.size() == 1)")
                .replace(members, members.replace("owner != null", "owner != null || this == NOTHING")).getBytes(StandardCharsets.UTF_8);
    }

    static void bindBranches(VerifiedLanguageSourceSet.Result selection, Map<Branch, LanguageSelectionReport.Binding> output) {
        var complete = FloatCompleteRuntimeProduct.bindings(selection.mixedFloat().numbers(),
                FloatDirectRuntimeProduct.slots(selection.mixedFloat().numbers()));
        var floatSlots = new HashMap<String, String>();
        complete.lines().skip(1).filter(row -> row.contains("\tchecked ")).forEach(row -> {
            var parts = row.split("\t");
            floatSlots.put(parts[1], parts[2]);
        });
        for (var branch : unit(selection, "Float").declarations()) {
            if (branch.topLevel() || branch.effectiveBackend() == BackendSelection.OTHER) continue;
            var member = switch (Objects.toString(branch.name(), "")) {
                case "" -> branch.syntax().equals("Constructor") ? "<init>" : "";
                case "hash" -> "hashCode";
                case "string" -> "toString";
                default -> branch.syntax().equals("AttributeDeclaration") ? SourceLibrarySymbols.getter(branch.name()) : branch.name();
            };
            var descriptor = floatSlots.get(member);
            if (descriptor != null) output.put(branch, new LanguageSelectionReport.Binding(LanguageRuntime.FLOAT, member, descriptor));
        }
        bind(selection, output, "Iterable", "getFromFirst", "Iterable", "getFromFirst", "(J)Ljava/lang/Object;", null);
        bind(selection, output, "String", "measure", "String", "measure", "(" + JAVA_STRING + "JJ)" + JAVA_STRING, null);
        bind(selection, output, "String", "repeat", "String", "repeat", "(" + JAVA_STRING + "J)" + JAVA_STRING, null);
        bind(selection, output, "String", "reversed", "String", "getReversed", "(" + JAVA_STRING + ")" + JAVA_STRING, null);
        bind(selection, output, "parseFloat", "parseFloat", "parseFloat_", "parseFloat", "(" + JAVA_STRING + ")Lceylon/language/Float;", null);
        bind(selection, output, "parseFloat", "parseFloatInternal", "parseFloatInternal_", "parseFloatInternal", "(" + JAVA_STRING + ")Ljava/lang/Object;", null);
        bind(selection, output, "parseFloat", "ParseFloatState", "parseFloatInternal_$State", "<type>", "Lceylon/language/parseFloatInternal_$State;", null);
        bind(selection, output, "parseFloat", "parseSuffix", "parseFloat_", "parseSuffix", "(I)J", null);
        bind(selection, output, "parseFloat", "nativeParseFloat", "parseFloat_", "nativeParseFloat", "(" + JAVA_STRING + ")D", BackendSelection.JVM);
        bind(selection, output, "formatFloat", "formatFloat", "formatFloat_", "formatFloat", FloatFormatHelpersRuntimeProduct.FORMAT_DESCRIPTOR, null);
        bind(selection, output, "formatFloat", "log10", "formatFloat_", "log10", "(D)D", BackendSelection.JVM);
        bind(selection, output, "formatFloat", "twoFiftyTwo", "formatFloat_", "twoFiftyTwo", "D", null);
        bind(selection, output, "formatFloat", "exponent", "formatFloat_", "exponent", "(D)J", null);
        bind(selection, output, "formatFloat", "halfEven", "formatFloat_", "halfEven", "(D)D", null);
        bind(selection, output, "formatFloat", "scaleByPowerOfTen", "formatFloat_", "scaleByPowerOfTen", "(DJ)D", null);
        bind(selection, output, "StringBuilder", "StringBuilder", "StringBuilder", "<type>", "Lceylon/language/StringBuilder;", BackendSelection.JVM);
        bind(selection, output, "StringBuilder", "append", "StringBuilder", "append", "(" + JAVA_STRING + ")Lceylon/language/StringBuilder;", BackendSelection.JVM);
        bind(selection, output, "StringBuilder", "appendCharacter", "StringBuilder", "appendCharacter", "(I)Lceylon/language/StringBuilder;", BackendSelection.JVM);
        bind(selection, output, "StringBuilder", "string", "StringBuilder", "getString", "()" + JAVA_STRING, BackendSelection.JVM);
        bind(selection, output, "StringBuilder", "iterator", "StringBuilder", "iterator", "()Lceylon/language/Iterator;", BackendSelection.JVM);
        var span = unit(selection, "Span");
        var iteratorSource = (Tree.Declaration) selection.mixedFloat().span().spanBody("iterator");
        int iteratorLine = iteratorSource.getIdentifier().getToken().getLine();
        var iterator = span.declarations().stream().filter(branch -> "iterator".equals(branch.name()) && branch.line() == iteratorLine)
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing checked Character Span iterator"));
        output.put(iterator, new LanguageSelectionReport.Binding("ceylon.language.CharacterSpan", "iterator", "()Lceylon/language/Iterator;",
                "Checked Character specialization for the formatter"));
    }

    private static VerifiedLanguageSourceSet.UnitResult unit(VerifiedLanguageSourceSet.Result selection, String name) {
        return SelectedArrayRuntimeProduct.unit(selection, LANGUAGE_SOURCE + name + ".ceylon");
    }

    private static void bind(VerifiedLanguageSourceSet.Result selection, Map<Branch, LanguageSelectionReport.Binding> output,
            String source, String name, String owner, String member, String descriptor, BackendSelection backend) {
        var matches = unit(selection, source).declarations().stream().filter(branch -> name.equals(branch.name())
                && !branch.syntax().equals("AttributeSetterDefinition") && branch.effectiveBackend() != BackendSelection.OTHER
                && (backend == null || branch.effectiveBackend() == backend)).toList();
        if (matches.size() != 1) throw new IllegalStateException("Unexpected mixed Float source binding: " + source + "." + name);
        output.put(matches.getFirst(), new LanguageSelectionReport.Binding("ceylon.language." + owner, member, descriptor,
                "Selected complete Float support"));
    }

    static String bindings(Path classes, VerifiedLanguageSourceSet.Result checked,
            List<FloatDirectRuntimeProduct.Slot> slots) throws IOException {
        var models = new HashMap<String, ClassModel>();
        var rows = new StringBuilder("kind\tsource_or_caller\towner\tmember\tdescriptor\tattribution\n");
        var complete = FloatCompleteRuntimeProduct.bindings(checked.mixedFloat().numbers(), slots);
        var owner = model(classes, models, FLOAT);
        var descriptorOwner = LanguageRuntime.TYPE_DESCRIPTOR.replace('.', '/');
        requireMethod(model(classes, models, descriptorOwner), "nothing", "()L" + descriptorOwner + ";");
        var abi = owner.methods().stream().filter(method -> !method.methodName().equalsString("<clinit>")).toList();
        if (abi.size() != 122 || abi.stream().filter(method -> method.flags().has(AccessFlag.BRIDGE)
                && method.flags().has(AccessFlag.SYNTHETIC)).count() != 18)
            throw new IOException("Unexpected mixed Float method or bridge inventory");
        for (var method : abi) {
            var flags = method.flags();
            row(rows, "classfile", FLOAT_SOURCE, FLOAT, method.methodName().stringValue(), method.methodType().stringValue(),
                    flags.has(AccessFlag.BRIDGE) ? "synthetic bridge" : flags.has(AccessFlag.STATIC) ? "static" : "instance");
        }
        for (var line : complete.lines().skip(1).toList()) {
            var fields = line.split("\t", -1);
            requireMethod(owner, fields[1], fields[2]);
            row(rows, "binding", "language/src/ceylon/language/Float.ceylon", FLOAT, fields[1], fields[2], fields[3]);
        }
        for (var entry : new TreeMap<>(HELPERS).entrySet()) {
            var binary = OWNER + entry.getKey();
            model(classes, models, binary);
            var source = LANGUAGE_SOURCE + entry.getValue() + ".ceylon";
            row(rows, "helper", source, binary, "<type>", "L" + binary + ";",
                    checked.sourceDigests().get(source) + ":" + NativeNumbers.digest(Files.readAllBytes(classes.resolve(binary + ".class"))));
        }
        for (var link : LINKS) {
            requireMethod(model(classes, models, link.target()), link.member(), link.descriptor());
            verifyLink(rows, model(classes, models, link.caller()), link, "shared-link");
        }
        verifyLink(rows, model(classes, models, PARSER),
                new Link(PARSER, PARSE_WRAPPER, "nativeParseFloat", "(" + JAVA_STRING + ")D"), "helper-link");
        verifyLink(rows, model(classes, models, PARSE_WRAPPER),
                new Link(PARSE_WRAPPER, "java/lang/Double", "parseDouble", "(" + JAVA_STRING + ")D"), "java.base");
        verifyLink(rows, model(classes, models, FORMATTER), new Link(FORMATTER, "java/lang/Math", "log10", "(D)D"), "java.base");
        return rows.toString();
    }

    private static void verifyLink(StringBuilder rows, ClassModel caller, Link link, String kind) throws IOException {
        var matches = caller.methods().stream().filter(method -> method.code().stream()
                .flatMap(code -> code.elementStream()).anyMatch(instruction -> instruction instanceof InvokeInstruction call
                        && call.owner().asInternalName().equals(link.target()) && call.name().equalsString(link.member())
                        && call.type().equalsString(link.descriptor()))).toList();
        if (matches.isEmpty()) throw new IOException("Missing mixed Float bytecode link: " + link);
        for (var method : matches) row(rows, kind, link.caller() + "." + method.methodName().stringValue()
                + method.methodType().stringValue(), link.target(), link.member(), link.descriptor(), "verified invocation");
    }

    private static ClassModel model(Path classes, Map<String, ClassModel> models, String owner) throws IOException {
        var existing = models.get(owner);
        if (existing != null) return existing;
        var parsed = ClassFile.of().parse(classes.resolve(owner + ".class"));
        if (!parsed.thisClass().asInternalName().equals(owner)) throw new IOException("Mismatched mixed Float owner: " + owner);
        models.put(owner, parsed);
        return parsed;
    }

    private static void requireMethod(ClassModel owner, String member, String descriptor) throws IOException {
        if (owner.methods().stream().noneMatch(method -> method.methodName().equalsString(member)
                && method.methodType().equalsString(descriptor)))
            throw new IOException("Missing mixed Float method: " + owner.thisClass().asInternalName() + "." + member + descriptor);
    }

    private static void row(StringBuilder out, String... columns) {
        out.append(String.join("\t", columns)).append('\n');
    }
}
