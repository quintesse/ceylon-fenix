package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Stages the pinned native producers and String's fully supplied split bridge. */
final class IterableEnumerationProduct {
    private static final String PACKAGE = "org.eclipse.ceylon.compiler.java.language.";
    private static final String NATIVE = "language/runtime/" + PACKAGE.replace('.', '/');
    static final String CONSTANT = PACKAGE + "ConstantIterable";
    static final String LAZY = PACKAGE + "LazyIterable";
    static final String TOKENS = PACKAGE + "StringTokens";
    static final String RECORD = "META-INF/ceylon-fenix/checked-iterable-enumerations.tsv";
    private static final String STRING_SOURCE = "language/src/ceylon/language/String.ceylon";
    private static final String STRING_NATIVE = "language/runtime/ceylon/language/String.java";
    private static final String STRING_PATH = "ceylon/language/String.java";
    private static final String TYPE = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    static final String SPLIT = "(Lceylon/language/Callable;ZZLceylon/language/Integer;)Lceylon/language/Iterable;";
    private static final String STATIC_SPLIT = "(Ljava/lang/String;" + SPLIT.substring(1);
    private static final int SPLIT_FIRST = 1871;
    private static final int SPLIT_LAST = 1894;
    private static final int STATIC_SPLIT_FIRST = 1896;
    private static final int STATIC_SPLIT_LAST = 1912;
    static final Map<String, String> PINS = Map.of(
            NATIVE + "ConstantIterable.java", "571ec7bddfa2047463f63e982fbb1916e63c7834a61c40bbf56ce56944a8612b",
            NATIVE + "LazyIterable.java", "81436464d818c0e5f3ca7771209ace1b310d6d3d36a346b0a2b9be309ffb01d6",
            NATIVE + "StringTokens.java", "d007c184fd97a2a5c9fff1f90317098be2ba9dc8d3e10cf92983287d44f777cf");
    private final StringBuilder rows = new StringBuilder("kind\tpath\traw_sha256\towner\tmember\tdescriptor\tevidence\n");
    private final List<String> nativeOwners = new ArrayList<>();

    static IterableEnumerationProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated,
            NativeSourceInventory inventory, Map<String, byte[]> inputs, byte[] rawString, Map<String, String> digests) throws IOException {
        var product = new IterableEnumerationProduct();
        var constant = product.stage(allocation, inventory, inputs, CONSTANT, "ConstantIterable<Element, Absent>",
                "ConstantIterable<Element, Absent extends ceylon.language.Null>", "$1", true);
        var lazy = product.stage(allocation, inventory, inputs, LAZY, "LazyIterable<Element, Absent>",
                "LazyIterable<Element, Absent extends ceylon.language.Null>", "$LazyIterator", false);
        var tokens = product.stage(allocation, inventory, inputs, TOKENS, "BaseIterable<String,java.lang.Object>",
                "BaseIterable<String,Null>", "$TokenIterator", false);
        for (var pair : List.of(new String[]{"getEmpty", "()Z"}, new String[]{"getSize", "()J"},
                new String[]{"longerThan", "(J)Z"}, new String[]{"shorterThan", "(J)Z"})) {
            allocation.requireSourceCall(constant, new Slot(CONSTANT, pair[0], pair[1]),
                    new Slot(LanguageRuntime.ITERABLE, pair[0], pair[1]), "ceylon/language/Iterable.java", Opcode.INVOKEINTERFACE);
            allocation.requireSourceCall(lazy, new Slot(LAZY, pair[0], pair[1]),
                    new Slot("ceylon.language.impl.BaseIterable", pair[0], pair[1]), "ceylon/language/impl/BaseIterable.java", Opcode.INVOKESPECIAL);
        }
        var evaluate = new Slot(LAZY, "$evaluate$", "(I)Ljava/lang/Object;");
        for (var pair : List.of(new String[]{"next", "()Ljava/lang/Object;"},
                new String[]{"flatten", "()Lceylon/language/Iterator;"}))
            allocation.requireSourceCall(lazy, new Slot(LAZY + "$LazyIterator", pair[0], pair[1]),
                    evaluate, lazy.path(), Opcode.INVOKEVIRTUAL);
        var separator = new Slot(LanguageRuntime.CALLABLE, "$call$", "(Ljava/lang/Object;)Ljava/lang/Object;");
        for (var member : List.of("isSeparator", "isRegular"))
            allocation.requireSourceCall(tokens, new Slot(TOKENS + "$TokenIterator", member, "()Z"),
                    separator, "ceylon/language/Callable.java", Opcode.INVOKEINTERFACE);
        product.split(allocation, generated, inventory.requireEntry(STRING_NATIVE), rawString, digests);
        return product;
    }

    private CheckedRuntimeAllocation.SourceUnit stage(CheckedRuntimeAllocation allocation, NativeSourceInventory inventory,
            Map<String, byte[]> inputs, String owner, String original, String adapted, String nested, boolean anonymous) throws IOException {
        var path = "language/runtime/" + owner.replace('.', '/') + ".java";
        var entry = inventory.requireEntry(path);
        var unit = allocation.reserveAdapted(entry);
        var projected = allocation.adapt(unit, inputs.get(path), java -> AppliedInterfaceGraph.replace(java, original, adapted));
        if (anonymous) allocation.sourceAnonymous(unit, owner + nested);
        else allocation.sourceNativeMember(unit, owner + nested);
        nativeOwners.add(owner);
        nativeOwners.add(owner + nested);
        row("adapted-native", path, entry.sha256(), owner, "", "", NativeNumbers.digest(projected));
        return unit;
    }

    private void split(CheckedRuntimeAllocation allocation, Map<String, String> generated,
            NativeSourceInventory.Entry nativeInput, byte[] rawString, Map<String, String> digests) throws IOException {
        var string = allocation.graph().unit(STRING_SOURCE).unit().compilationUnit().getUnit().getStringDeclaration();
        var declaration = string.getDirectMember("split", null, false);
        var site = allocation.graph().sites(declaration).stream().filter(candidate -> candidate.syntax() instanceof Tree.AnyMethod
                && candidate.nativeProviders().contains(STRING_NATIVE)).findFirst().orElseThrow();
        var syntax = (Tree.AnyMethod) site.syntax();
        var formals = syntax.getDeclarationModel().getFirstParameterList().getParameters();
        var unit = syntax.getUnit();
        if (!formals.stream().map(parameter -> parameter.getName()).toList().equals(
                List.of("splitting", "discardSeparators", "groupSeparators", "limit"))
                || !(formals.getFirst().getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function predicate)
                || !predicate.getType().isExactly(unit.getBooleanType())
                || predicate.getFirstParameterList().getParameters().size() != 1
                || !predicate.getFirstParameterList().getParameters().getFirst().getType().isExactly(unit.getCharacterType())
                || !formals.get(1).getType().isExactly(unit.getBooleanType())
                || !formals.get(2).getType().isExactly(unit.getBooleanType())
                || !formals.getLast().getType().isExactly(unit.getOptionalType(unit.getIntegerType()))
                || !syntax.getDeclarationModel().getType().isExactly(
                        unit.getIterableDeclaration().appliedType(null, List.of(unit.getStringType(), unit.getNothingType()))))
            throw new IllegalStateException(site.location() + ": unexpected checked split signature");
        allocation.claimContributionOwner(string, CheckedRuntimeAllocation.Writer.SHARED, LanguageRuntime.STRING, STRING_PATH);
        var instance = allocation.contribution(syntax, new Slot(LanguageRuntime.STRING, "split", SPLIT), "checked-native-split");
        var staticSlot = allocation.contribution(syntax, new Slot(LanguageRuntime.STRING, "split", STATIC_SPLIT), "derived-static-split");
        allocation.requireNativeSpan(syntax, instance, nativeInput, rawString, SPLIT_FIRST, SPLIT_LAST);
        allocation.requireNativeSpan(syntax, staticSlot, nativeInput, rawString, STATIC_SPLIT_FIRST, STATIC_SPLIT_LAST);
        var constructor = new Slot(TOKENS, "<init>", "(Ljava/lang/String;Lceylon/language/Callable;ZZLceylon/language/Integer;)V");
        allocation.checkDerivedInvocation(instance, constructor, Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(staticSlot, constructor, Opcode.INVOKESPECIAL);
        var lines = new String(rawString, StandardCharsets.UTF_8).lines().toList();
        var java = String.join("\n", lines.subList(SPLIT_FIRST - 1, STATIC_SPLIT_LAST))
                .replace("new StringTokens(", "new " + TOKENS + "(");
        for (var annotation : List.of("TypeInfo", "Defaulted", "Name", "FunctionalParameter", "Ignore"))
            java = java.replace("@" + annotation, "@org.eclipse.ceylon.compiler.java.metadata." + annotation);
        var bodies = java;
        generated.compute(STRING_PATH, (path, source) -> source.substring(0, source.lastIndexOf('}')) + "\n" + bodies + "\n}\n");
        var singleton = (org.eclipse.ceylon.model.typechecker.model.Class) syntax.getUnit().getLanguageModuleDeclaration("Singleton");
        var element = singleton.getParameterList().getParameters().getFirst();
        if (element.getType().getDeclaration() != singleton.getTypeParameters().getFirst())
            throw new IllegalStateException("Missing checked Singleton element carrier");
        generated.compute("ceylon/language/Singleton.java", (path, source) -> AppliedInterfaceGraph.replace(source,
                "|| nullable.equals(elementType)", "|| String.$TypeDescriptor$.equals(elementType) && "
                        + element.getName() + " instanceof String\n                || nullable.equals(elementType)")
                .replace("an Integer, Integer? or Character descriptor", "an Integer, Integer?, Character or String descriptor"));
        row("constructor-carrier", "language/src/ceylon/language/Singleton.ceylon",
                digests.get("language/src/ceylon/language/Singleton.ceylon"), "ceylon.language.Singleton", "<init>",
                "(" + TYPE + "Ljava/lang/Object;)V", "checked Element substituted with the native String descriptor and boxed payload");
        row("checked", STRING_SOURCE, digests.get(STRING_SOURCE), instance.owner(), instance.member(), instance.descriptor(), site.location());
        row("native-span", STRING_NATIVE, NativeNumbers.digest(rawString), instance.owner(), instance.member(),
                instance.descriptor(), SPLIT_FIRST + "-" + SPLIT_LAST);
        row("native-span", STRING_NATIVE, NativeNumbers.digest(rawString), staticSlot.owner(), staticSlot.member(),
                staticSlot.descriptor(), STATIC_SPLIT_FIRST + "-" + STATIC_SPLIT_LAST);
    }

    void record(Path classes) throws IOException {
        for (var nativeOwner : nativeOwners) {
            var path = nativeOwner.replace('.', '/') + ".class";
            row("class", path, "", nativeOwner, "", "", NativeNumbers.digest(Files.readAllBytes(classes.resolve(path))));
        }
        Files.writeString(classes.resolve(RECORD), rows, StandardCharsets.UTF_8);
    }

    private void row(String... columns) { rows.append(String.join("\t", columns)).append('\n'); }
}
