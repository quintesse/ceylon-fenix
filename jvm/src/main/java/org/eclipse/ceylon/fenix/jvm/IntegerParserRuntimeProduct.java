package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Links the whole checked Integer parser unit and the three pinned native forwarders. */
final class IntegerParserRuntimeProduct {
    static final String SOURCE = "language/src/ceylon/language/parseInteger.ceylon";
    static final String SHA = "ae696d3a74924724b05274e2006071a5c7234cbdb1f1baff79a830a21e9eb994";
    static final String NATIVE = "language/runtime/ceylon/language/Integer.java";
    static final String WRAPPER = "ceylon.language.parseInteger_";
    static final String INTERNAL = "ceylon.language.parseIntegerInternal_";
    static final String BINDINGS = "checked-integer-parser.tsv";
    private static final String TEXT = "Ljava/lang/String;";
    private static final String BOX = "Lceylon/language/Integer;";
    private static final String RESULT = "Ljava/lang/Object;";
    private static final String CHARACTER = "Lceylon/language/Character;";
    private static final String[] VALUES = {"minRadix", "maxRadix", "aIntLower", "aIntUpper", "zeroInt"};
    private static final Map<String, String> SLOTS = Map.of(
            "parseInteger", "(" + TEXT + "J)" + BOX,
            "parseIntegerInternal", "(" + TEXT + "J)" + RESULT,
            "parseIntegerExponent", "(I)" + BOX, "parseDigit", "(IJ)" + BOX);
    private static final List<RawMethod> NATIVE_METHODS = List.of(
            new RawMethod(359, 362, "parse$radix", "(" + TEXT + ")J", INTERNAL, "parseIntegerInternal$radix", "(" + TEXT + ")J"),
            new RawMethod(364, 367, "parse", "(" + TEXT + ")" + RESULT, LanguageRuntime.INTEGER, "parse", "(" + TEXT + "J)" + RESULT),
            new RawMethod(369, 376, "parse", "(" + TEXT + "J)" + RESULT, INTERNAL, "parseIntegerInternal", "(" + TEXT + "J)" + RESULT));
    private record RawMethod(int first, int last, String name, String descriptor, String owner, String member, String target) {}

    enum Surface {
        WRAPPER(IntegerParserRuntimeProduct.WRAPPER, "parseInteger"), STATIC(LanguageRuntime.INTEGER, "parse");
        final String owner;
        final String member;
        Surface(String owner, String member) { this.owner = owner; this.member = member; }
    }

    record Checked(CheckedUnit unit, List<Tree.Declaration> declarations, Set<Declaration> methods, Set<Declaration> constants) {}

    static Surface target(Tree.StaticMemberOrTypeExpression member, Unit unit) {
        var target = member.getDeclaration();
        if (target == unit.getLanguageModuleDeclaration("parseInteger") && member instanceof Tree.BaseMemberExpression)
            return Surface.WRAPPER;
        if (target == unit.getIntegerDeclaration().getDirectMember("parse", null, false)
                && (member instanceof Tree.BaseMemberExpression || member instanceof Tree.QualifiedMemberExpression qualified
                && qualified.getPrimary() instanceof Tree.BaseTypeExpression owner && owner.getDeclaration() == unit.getIntegerDeclaration()
                && qualified.getMemberOperator() instanceof Tree.MemberOp))
            return Surface.STATIC;
        return null;
    }

    static boolean admittedDeclaration(Declaration declaration, Unit unit) {
        return declaration == unit.getLanguageModuleDeclaration("parseInteger")
                || declaration == unit.getIntegerDeclaration().getDirectMember("parse", null, false);
    }

    static void emit(VerifiedLanguageSourceSet.Result selection, byte[] raw, Map<String, String> generated) {
        var source = SelectedArrayRuntimeProduct.unit(selection, SOURCE);
        var checking = source.unit().compilationUnit().getUnit();
        var first = checking.getStringDeclaration().getDirectMember("first", null, false);
        if (!(first instanceof Value value) || !value.isNative()
                || !value.getType().isExactly(checking.getOptionalType(checking.getCharacterType())))
            throw new IllegalStateException("Invalid checked String.first binding for Integer parsing");
        var constants = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        var methods = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        var declarations = new ArrayList<Tree.Declaration>();
        for (var site : source.selectedDeclarations()) {
            var syntax = site.declaration();
            var model = syntax.getDeclarationModel();
            if (!site.branch().topLevel() || !model.isToplevel() || model.isShared() != model.getName().equals("parseInteger"))
                throw new IllegalStateException("Unexpected checked Integer parser declaration: " + model);
            if (syntax instanceof Tree.AnyMethod && SLOTS.containsKey(model.getName())) methods.add(model);
            else if (syntax instanceof Tree.AttributeDeclaration attribute && List.of(VALUES).contains(model.getName())
                    && attribute.getSpecifierOrInitializerExpression() != null) constants.add(model);
            else throw new IllegalStateException("Unexpected checked Integer parser declaration: " + model);
            declarations.add(syntax);
        }
        if (methods.size() != 4 || constants.size() != 5 || !SHA.equals(selection.sourceDigests().get(SOURCE))
                || !SHA.equals(NativeNumbers.digest(raw)))
            throw new IllegalStateException("Incomplete pinned Integer parser");
        var diagnostics = new ArrayList<Diagnostic>();
        var lower = new ScalarLowering(diagnostics, List.of(new SourceUnit(SOURCE, "ceylon.language", new String(raw, StandardCharsets.UTF_8))));
        var lowered = lower.lowerIntegerParser(new Checked(source.unit(), List.copyOf(declarations), methods, constants),
                selection.mixedFloat().numbers());
        if (lowered == null) throw new IllegalStateException("Cannot lower checked Integer parser: " + diagnostics);
        var internal = new ArrayList<JavaEmitter.CheckedStaticMethod>();
        var wrapper = new ArrayList<JavaEmitter.CheckedStaticMethod>();
        for (var slot : lowered.methods().entrySet()) {
            var method = slot.getValue();
            boolean shared = slot.getKey().isShared();
            var group = shared ? wrapper : internal;
            group.add(new JavaEmitter.CheckedStaticMethod(method, shared));
            var provider = lowered.defaults().get(slot.getKey());
            if (provider != null) {
                group.add(new JavaEmitter.CheckedStaticMethod(provider, shared));
                if (shared) {
                    var previous = provider.parameters().getFirst();
                    var input = new LocalRead(previous.type(), previous.binding(), provider.location());
                    var radix = new RuntimeCall(Kind.INTEGER, WRAPPER, provider.binding(), List.of(input), provider.location());
                    var call = new RuntimeCall(method.result(), WRAPPER, method.binding(), List.of(input, radix), method.location());
                    var forward = new Statement("return", null, method.result(), call, List.of(), List.of(), method.location());
                    group.add(new JavaEmitter.CheckedStaticMethod(new Function(method.binding(), method.result(),
                            provider.parameters(), List.of(forward), method.location(), BodyKind.IMPLEMENTED, null), true));
                }
            }
        }
        generated.put(path(INTERNAL, ".java"), JavaEmitter.emitCheckedHolder("ceylon.language", "parseIntegerInternal_", false, internal, lowered.fields()));
        generated.put(path(WRAPPER, ".java"), JavaEmitter.emitCheckedHolder("ceylon.language", "parseInteger_", true, wrapper, List.of()));
    }

    static String nativeMembers(List<String> lines) {
        var text = new StringBuilder();
        for (var method : NATIVE_METHODS) {
            var fragment = String.join("\n", lines.subList(method.first() - 1, method.last())) + "\n";
            if (!fragment.contains(" " + method.name() + "(")
                    || !fragment.contains(method.member() + "(") || !fragment.stripTrailing().endsWith("}"))
                throw new IllegalStateException("Unexpected pinned native Integer parser forwarder: " + method);
            text.append(fragment).append('\n');
        }
        return text.toString();
    }

    static void bindBranches(VerifiedLanguageSourceSet.Result selection,
            Map<VerifiedLanguageSourceSet.Branch, LanguageSelectionReport.Binding> output) {
        var unit = SelectedArrayRuntimeProduct.unit(selection, SOURCE);
        for (var branch : unit.declarations()) {
            var owner = branch.name().equals("parseInteger") ? WRAPPER : INTERNAL;
            output.put(branch, new LanguageSelectionReport.Binding(owner, branch.name(), SLOTS.getOrDefault(branch.name(), "J"),
                    "Checked original Integer parser"));
        }
        for (var branch : SelectedArrayRuntimeProduct.unit(selection, "language/src/ceylon/language/Integer.ceylon").declarations())
            if ("parse".equals(branch.name()) && branch.effectiveBackend() != VerifiedLanguageSourceSet.BackendSelection.OTHER)
                output.put(branch, new LanguageSelectionReport.Binding(LanguageRuntime.INTEGER, "parse", "(" + TEXT + "J)" + RESULT,
                        "Verified native forwarder to checked Integer parser"));
        for (var branch : SelectedArrayRuntimeProduct.unit(selection, "language/src/ceylon/language/String.ceylon").declarations())
            if ("first".equals(branch.name()) && branch.effectiveBackend() != VerifiedLanguageSourceSet.BackendSelection.OTHER)
                output.put(branch, new LanguageSelectionReport.Binding(LanguageRuntime.STRING, "getFirst", "(" + TEXT + ")" + CHARACTER,
                        "Verified native nullable first code point"));
    }

    static String bindings(Path classes, VerifiedLanguageSourceSet.Result selection, byte[] nativeSource, byte[] nativeString)
            throws IOException {
        var rows = new StringBuilder("kind\tsource\tsha256\tname\tline\towner\tmember\tdescriptor\ttarget\n");
        var unit = SelectedArrayRuntimeProduct.unit(selection, SOURCE);
        for (var branch : unit.declarations()) {
            var owner = branch.name().equals("parseInteger") ? WRAPPER : INTERNAL;
            var slot = SLOTS.getOrDefault(branch.name(), "J");
            if (slot.equals("J")) {
                var output = ClassFile.of().parse(classes.resolve(path(owner, ".class")));
                if (output.fields().stream().noneMatch(f -> f.fieldName().equalsString(branch.name()) && f.fieldType().equalsString("J")))
                    throw new IOException("Missing checked Integer parser constant: " + branch.name());
            } else requireMethod(classes, owner, branch.name(), slot);
            row(rows, slot.equals("J") ? "constant" : "checked", SOURCE, SHA, branch.name(), Integer.toString(branch.line()),
                    owner, branch.name(), slot, "");
        }
        for (var function : unit.selectedDeclarations()) if (function.declaration() instanceof Tree.AnyMethod method
                && method.getParameterLists().getFirst().getParameters().getLast().getParameterModel().isDefaulted()) {
            var name = method.getDeclarationModel().getName();
            var owner = method.getDeclarationModel().isShared() ? WRAPPER : INTERNAL;
            var line = method.getParameterLists().getFirst().getParameters().getLast().getToken().getLine();
            requireMethod(classes, owner, name + "$radix", "(" + TEXT + ")J");
            row(rows, "checked-default", SOURCE, SHA, name, Integer.toString(line), owner, name + "$radix", "(" + TEXT + ")J", "");
        }
        requireCall(classes, WRAPPER, "parseInteger", "(" + TEXT + ")" + BOX, WRAPPER, "parseInteger$radix", "(" + TEXT + ")J");
        requireCall(classes, WRAPPER, "parseInteger", "(" + TEXT + "J)" + BOX, INTERNAL, "parseIntegerInternal", "(" + TEXT + "J)" + RESULT);
        var nativeLines = new String(nativeSource, StandardCharsets.UTF_8).lines().toList();
        var nativeDigest = NativeNumbers.digest(nativeSource);
        for (var method : NATIVE_METHODS) {
            requireCall(classes, LanguageRuntime.INTEGER, method.name(), method.descriptor(), method.owner(), method.member(), method.target());
            var span = String.join("\n", nativeLines.subList(method.first() - 1, method.last())) + "\n";
            row(rows, "native-forward", NATIVE, nativeDigest, method.name(), method.first() + "–" + method.last(),
                    LanguageRuntime.INTEGER, method.name(), method.descriptor(),
                    method.owner() + "." + method.member() + method.target() + " " + NativeNumbers.digest(span.getBytes(StandardCharsets.UTF_8)));
        }
        var first = "(" + TEXT + ")" + CHARACTER;
        requireCall(classes, LanguageRuntime.STRING, "getFirst", first, "java.lang.String", "isEmpty", "()Z");
        requireCall(classes, LanguageRuntime.STRING, "getFirst", first, "java.lang.String", "codePointAt", "(I)I");
        var firstStart = StringRuntimeProduct.INTEGER_PARSER_FIRST_START;
        var firstEnd = StringRuntimeProduct.INTEGER_PARSER_FIRST_END;
        var stringLines = new String(nativeString, StandardCharsets.UTF_8).lines().toList();
        var firstSource = String.join("\n", stringLines.subList(firstStart - 1, firstEnd)) + "\n";
        row(rows, "native-string", "language/runtime/ceylon/language/String.java", NativeNumbers.digest(nativeString),
                "first", firstStart + "–" + firstEnd, LanguageRuntime.STRING, "getFirst", first,
                NativeNumbers.digest(firstSource.getBytes(StandardCharsets.UTF_8)));
        var descriptor = SLOTS.get("parseIntegerInternal");
        for (var slot : List.of("getFirst", "getFromFirst", "getSize", "contains")) {
            var target = "(" + TEXT + switch (slot) {
                case "getFirst" -> ")" + CHARACTER;
                case "getFromFirst" -> "J)" + CHARACTER;
                case "getSize" -> ")J";
                default -> "Ljava/lang/Object;)Z";
            };
            requireCall(classes, INTERNAL, "parseIntegerInternal", descriptor, LanguageRuntime.STRING, slot, target);
            row(rows, "string-link", SOURCE, SHA, "parseIntegerInternal", "", LanguageRuntime.STRING, slot, target, INTERNAL);
        }
        return rows.toString();
    }

    private static java.lang.classfile.MethodModel requireMethod(Path classes, String owner, String name, String descriptor) throws IOException {
        var output = ClassFile.of().parse(classes.resolve(path(owner, ".class")));
        return output.methods().stream().filter(method -> method.methodName().equalsString(name) && method.methodType().equalsString(descriptor))
                .findFirst().orElseThrow(() -> new IOException("Missing checked Integer parser member: " + owner + "." + name + descriptor));
    }

    private static void requireCall(Path classes, String owner, String name, String descriptor,
            String targetOwner, String target, String targetDescriptor) throws IOException {
        var method = requireMethod(classes, owner, name, descriptor);
        if (method.code().stream().flatMap(code -> code.elementStream()).noneMatch(instruction -> instruction instanceof InvokeInstruction call
                && call.owner().asInternalName().equals(path(targetOwner, "")) && call.name().equalsString(target)
                && call.type().equalsString(targetDescriptor)))
            throw new IOException("Missing checked Integer parser call: " + owner + "." + name + " -> " + targetOwner + "." + target);
    }

    private static String path(String owner, String extension) { return owner.replace('.', '/') + extension; }
    private static void row(StringBuilder result, String... columns) { result.append(String.join("\t", columns)).append('\n'); }
}
