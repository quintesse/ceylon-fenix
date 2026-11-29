package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.TYPE;
import static org.eclipse.ceylon.fenix.jvm.IterableTableProduct.derived;

/** Single checked and native staging path for registered argument sequences. */
final class CallableSequenceProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-callable-sequences.tsv";
    static final String NATIVE = "language/runtime/ceylon/language/unflatten_.java";
    static final String NATIVE_SHA = "3b55e63fd7714c0d307d66542981e1c2a0078a8dd0643e99d0278a5b260ded17";
    static final String UTIL_INPUT = "callable-sequence-util-excerpt.java.txt";
    static final String UTIL_INPUT_SHA = "c00397966ad12d500ea43c06a5909a2a0f02b57a9d9c320a367be35db53ce0d4";
    static final String VARIADIC_RECORD = "META-INF/ceylon-fenix/checked-variadic-sequences.tsv";
    static final String VARIADIC_INPUT = "variadic-sequence-util-excerpt.java.txt";
    static final String VARIADIC_INPUT_SHA = "9c8ae74f98947cd7631b7ee35029df427b9f030e528bb431a0fad855e699a2ec";
    static final String UTIL = "org.eclipse.ceylon.compiler.java.Util";
    static final String APPLY = "ceylon.language.apply_";
    static final String UNFLATTEN = "ceylon.language.unflatten_";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String CALLABLE = "Lceylon/language/Callable;";
    private static final String SEQUENTIAL = "Lceylon/language/Sequential;";
    private static final String ARRAY = "[" + OBJECT;
    static final Slot INVOKE = new Slot(UTIL, "apply", "(" + CALLABLE + SEQUENTIAL + TYPE + ")" + OBJECT);
    static final Slot CHECKED_APPLY = new Slot(APPLY, "apply", "(" + TYPE + TYPE + CALLABLE + SEQUENTIAL + ")" + OBJECT);
    static final Slot CHECKED_UNFLATTEN = new Slot(UNFLATTEN, "unflatten", "(" + TYPE + TYPE + CALLABLE + ")" + CALLABLE);
    private static final Slot COPY = new Slot(UTIL, "toArray", "(Lceylon/language/List;" + ARRAY + ARRAY + ")" + ARRAY);
    private static final Slot SUFFIX = new Slot(UTIL, "safeSpanFrom", "(" + SEQUENTIAL + "I" + TYPE + ")" + SEQUENTIAL);
    private static final Slot SEQUENTIAL_COPY = new Slot(UTIL, "sequentialCopy",
            "(" + TYPE + "II" + ARRAY + SEQUENTIAL + "Z)" + SEQUENTIAL);
    private static final Slot BOXED_SPAN_FROM = new Slot(LanguageRuntime.SEQUENTIAL, "spanFrom", "(Lceylon/language/Integer;)" + SEQUENTIAL);
    private static final Slot VARIADIC_INDEX = new Slot(LanguageRuntime.CALLABLE, "$getVariadicParameterIndex$", "()S");
    private static final Slot SIZE = new Slot(LanguageRuntime.SEQUENTIAL, "getSize", "()J");
    private static final Slot TO_INT = new Slot(UTIL, "toInt", "(J)I");
    private static final Slot GET = new Slot(LanguageRuntime.SEQUENTIAL, "getFromFirst", "(J)" + OBJECT);
    private static final List<String> FIXED = List.of("()", "(" + OBJECT + ")", "(" + OBJECT.repeat(2) + ")",
            "(" + OBJECT.repeat(3) + ")", "(" + ARRAY + ")");
    private static final List<Slot> CALLS = FIXED.stream().map(ending ->
            new Slot(LanguageRuntime.CALLABLE, "$call$", ending + OBJECT)).toList();
    private static final List<Slot> VARIADIC_CALLS = List.of("(" + SEQUENTIAL + ")", "(" + OBJECT + SEQUENTIAL + ")",
            "(" + OBJECT.repeat(2) + SEQUENTIAL + ")", "(" + OBJECT.repeat(3) + SEQUENTIAL + ")",
            "(" + ARRAY + ")").stream().map(ending ->
                new Slot(LanguageRuntime.CALLABLE, "$callvariadic$", ending + OBJECT)).toList();
    private final CheckedRuntimeAllocation allocation;
    private final CheckedRuntimeAllocation.SourceUnit util;

    CallableSequenceProduct(CheckedRuntimeAllocation allocation, NativeSourceInventory inventory, byte[] unflatten) throws IOException {
        this.allocation = allocation;
        var apply = checked("apply");
        var parameters = apply.getDeclarationModel().getFirstParameterList().getParameters();
        if (parameters.size() != 2 || !(apply.getSpecifierExpression().getExpression().getTerm() instanceof Tree.InvocationExpression invoke)
                || !(invoke.getPrimary() instanceof Tree.BaseMemberExpression function)
                || function.getDeclaration() != parameters.getFirst().getModel()
                || invoke.getPositionalArgumentList().getPositionalArguments().size() != 1
                || !(invoke.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.SpreadArgument spread)
                || !(spread.getExpression().getTerm() instanceof Tree.BaseMemberExpression arguments)
                || arguments.getDeclaration() != parameters.getLast().getModel()
                || !invoke.getTypeModel().isExactly(apply.getDeclarationModel().getType()))
            throw new IOException("Unexpected checked apply body and argument sequence");
        var source = allocation.reserveSource(apply.getDeclarationModel());
        allocation.claimContributionOwner(apply.getDeclarationModel(), CheckedRuntimeAllocation.Writer.SHARED, APPLY, source.path());
        bind(source, apply, CHECKED_APPLY, "checked-fixed-argument-sequence");
        allocation.define(source, """
                package ceylon.language;

                import org.eclipse.ceylon.compiler.java.Util;
                import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.Method;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                @Ceylon(major = 8)
                @Method
                @SharedAnnotation$annotation$
                public final class apply_ {
                    private apply_() {}

                    @TypeParameters({@TypeParameter(value = "Return"),
                      @TypeParameter(value = "Args", satisfies = "ceylon.language::Sequential<ceylon.language::Anything>")})
                    public static <Return, Args extends Sequential<?>> Return apply(
                            @Ignore TypeDescriptor $reifiedReturn, @Ignore TypeDescriptor $reifiedArgs,
                            Callable<? extends Return> f, Args args) {
                        return Util.apply(f, args, null);
                    }
                }
                """);
        util = allocation.reserveDerivedSource(apply.getDeclarationModel(), UTIL);
        derived(allocation, util, apply, INVOKE, "checked-fixed-invocation-helper");
        derived(allocation, util, apply, COPY, "pinned-native-list-argument-copy");
        derived(allocation, util, apply, SUFFIX, "pinned-native-safe-span-from");
        derived(allocation, util, apply, SEQUENTIAL_COPY, "pinned-native-reified-sequential-copy");
        allocation.requireSourceCall(util, INVOKE, SUFFIX, util.path(), Opcode.INVOKESTATIC);
        allocation.requireSourceCall(util, SUFFIX, SEQUENTIAL_COPY, util.path(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(SUFFIX, BOXED_SPAN_FROM, Opcode.INVOKEINTERFACE);
        for (var call : VARIADIC_CALLS) allocation.checkDerivedInvocation(INVOKE, call, Opcode.INVOKEINTERFACE);
        allocation.requireSourceCall(source, CHECKED_APPLY, INVOKE, util.path(), Opcode.INVOKESTATIC);
        allocation.contributionCall(apply, invoke, function.getDeclaration(), CHECKED_APPLY, INVOKE, Opcode.INVOKESTATIC);
        allocation.requireSourceCall(util, INVOKE, COPY, util.path(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(INVOKE, VARIADIC_INDEX, Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(INVOKE, TO_INT, Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(INVOKE, SIZE, Opcode.INVOKEINTERFACE);
        allocation.checkInheritedInvocation(INVOKE, GET, new Slot(LanguageRuntime.LIST, GET.member(), GET.descriptor()),
                Opcode.INVOKEINTERFACE);
        for (var call : CALLS) allocation.checkDerivedInvocation(INVOKE, call, Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(COPY, new Slot(LanguageRuntime.LIST, "iterator", "()Lceylon/language/Iterator;"), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(COPY, new Slot(LanguageRuntime.ITERATOR, "next", "()" + OBJECT), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(COPY, new Slot(LanguageRuntime.SINGLETON, "get_", "()Lceylon/language/Finished;"), Opcode.INVOKESTATIC);
        unflatten(inventory, unflatten);
    }

    private Tree.MethodDeclaration checked(String name) {
        return (Tree.MethodDeclaration) allocation.graph().unit("language/src/ceylon/language/" + name + ".ceylon")
                .unit().compilationUnit().getDeclarations().getFirst();
    }

    private void unflatten(NativeSourceInventory inventory, byte[] raw) throws IOException {
        var syntax = checked("unflatten");
        if (!syntax.getDeclarationModel().isNative() || syntax.getDeclarationModel().getTypeParameters().size() != 2
                || syntax.getDeclarationModel().getFirstParameterList().getParameters().size() != 1)
            throw new IOException("Unexpected checked native unflatten signature");
        var provider = inventory.requireEntry(NATIVE);
        var source = allocation.reserveWhole(provider);
        allocation.whole(source, raw);
        allocation.contribution(syntax, CHECKED_UNFLATTEN, "checked-native-unflatten-factory");
        allocation.requireNativeSpan(syntax, CHECKED_UNFLATTEN, provider, raw, 29, 79);
        var anonymous = UNFLATTEN + "$1";
        allocation.sourceAnonymous(source, anonymous);
        for (var ending : FIXED) {
            var slot = new Slot(anonymous, "$call$", ending + OBJECT);
            allocation.contribution(syntax, slot, "derived-unflatten-outer-callable");
            allocation.requireAnonymousBody(source, syntax, slot);
            if (ending.equals(FIXED.get(1))) allocation.requireSourceCall(source, slot, INVOKE, util.path(), Opcode.INVOKESTATIC);
        }
    }

    private void bind(CheckedRuntimeAllocation.SourceUnit source, Tree.MethodDeclaration syntax, Slot slot, String role) {
        allocation.contribution(syntax, slot, role);
        allocation.requireBody(source, syntax, slot);
    }

    void util(byte[] base, byte[] excerpt, byte[] variadic) throws IOException {
        var lines = new String(excerpt, StandardCharsets.UTF_8).lines().toList();
        var suffixLines = new String(variadic, StandardCharsets.UTF_8).lines().toList();
        if (lines.size() != 115 || suffixLines.size() != 53)
            throw new IOException("Unexpected callable Util excerpt size");
        var source = new String(base, StandardCharsets.UTF_8);
        var listCopy = range(lines, 10, 30);
        var apply = originalApply(lines, 1642, 1726).replace("new java.lang.Object[toInt(arguments.getSize())]);",
                "new java.lang.Object[toInt(arguments.getSize())], NO_ELEMENTS);");
        var suffix = range(suffixLines, 10, 53);
        var imports = """
                import ceylon.language.Callable;
                import ceylon.language.Integer;
                import ceylon.language.Iterator;
                import ceylon.language.Sequential;
                import ceylon.language.empty_;
                import ceylon.language.finished_;
                import org.eclipse.ceylon.compiler.java.language.ObjectArrayIterable;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                """;
        // Keep the original Util members' java.lang.Integer resolution.
        imports = imports.replace("import ceylon.language.Integer;\n", "");
        suffix = suffix.replace("Integer.instance(start)", "ceylon.language.Integer.instance(start)");
        source = source.replace("package org.eclipse.ceylon.compiler.java;", "package org.eclipse.ceylon.compiler.java;\n" + imports);
        allocation.define(util, source.substring(0, source.lastIndexOf('}'))
                + "    private static final java.lang.Object[] NO_ELEMENTS = {};\n" + listCopy + apply + suffix + "}\n");
    }

    private static String originalApply(List<String> lines, int first, int last) {
        return range(lines, first - 1642 + 31, last - 1642 + 31);
    }

    private static String range(List<String> lines, int first, int last) {
        return String.join("\n", lines.subList(first - 1, last)) + "\n";
    }

    void record(Path classes) throws IOException {
        verifyRoutes(classes);
        Files.writeString(classes.resolve(RECORD), """
                kind\tsource\tspan\towner\tprovider
                checked\tlanguage/src/ceylon/language/apply.ceylon\t40\tceylon.language.apply_\tUtil.apply
                native-whole\tlanguage/runtime/ceylon/language/unflatten_.java\t1-79\tceylon.language.unflatten_\tUtil.apply
                native-fixed\tlanguage/runtime/org/eclipse/ceylon/compiler/java/Util.java\t1642-1649,1654,1664-1665,1680-1682,1701-1703\torg.eclipse.ceylon.compiler.java.Util\tCallable.$call$
                native-copy\tlanguage/runtime/org/eclipse/ceylon/compiler/java/Util.java\t945-965\torg.eclipse.ceylon.compiler.java.Util\tList.iterator
                """);
        Files.writeString(classes.resolve(VARIADIC_RECORD), """
                kind\tsource\tspan\towner\tprovider
                native-dispatch\tlanguage/runtime/org/eclipse/ceylon/compiler/java/Util.java\t1642-1726\torg.eclipse.ceylon.compiler.java.Util\tCallable.$call$ and $callvariadic$
                native-suffix\tlanguage/runtime/org/eclipse/ceylon/compiler/java/Util.java\t1735-1749\torg.eclipse.ceylon.compiler.java.Util\tSequential.spanFrom
                native-typed-copy\tlanguage/runtime/org/eclipse/ceylon/compiler/java/Util.java\t1409-1437\torg.eclipse.ceylon.compiler.java.Util\tObjectArrayIterable.sequence
                """);
    }

    private static void verifyRoutes(Path classes) throws IOException {
        var method = CheckedOrderingRuntimeProduct.verify(classes, new HashMap<String, ClassModel>(), INVOKE);
        var expected = new ArrayList<>(List.of(VARIADIC_INDEX, SIZE, TO_INT, CALLS.getFirst()));
        for (int arity = 1; arity <= 4; arity++) {
            for (int index = 0; index < arity; index++) {
                for (int i = 0; i < index; i++) expected.add(GET);
                expected.add(SUFFIX);
                expected.add(VARIADIC_CALLS.get(index));
            }
            if (arity < 4) for (int i = 0; i < arity; i++) expected.add(GET);
            else expected.addAll(List.of(SIZE, TO_INT, COPY));
            expected.add(CALLS.get(arity));
        }
        expected.addAll(List.of(SIZE, TO_INT, new Slot("java.lang.Math", "min", "(II)I"), SIZE,
                new Slot(LanguageRuntime.SEQUENTIAL, "iterator", "()Lceylon/language/Iterator;"),
                new Slot(LanguageRuntime.ITERATOR, "next", "()" + OBJECT),
                new Slot(LanguageRuntime.SINGLETON, "get_", "()Lceylon/language/Finished;"),
                SUFFIX, VARIADIC_CALLS.getLast(), CALLS.getLast()));
        var actual = method.code().orElseThrow().elementStream()
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .map(call -> new Slot(call.owner().asInternalName().replace('/', '.'), call.name().stringValue(), call.type().stringValue()))
                .toList();
        if (!actual.equals(expected))
            throw new IOException("Staged callable argument sequence routes disagree: " + actual);
    }
}
