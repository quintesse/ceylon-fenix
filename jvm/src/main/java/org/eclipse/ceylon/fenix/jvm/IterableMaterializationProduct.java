package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.*;
import static org.eclipse.ceylon.fenix.jvm.IterableTableProduct.derived;
import static org.eclipse.ceylon.fenix.jvm.CheckedSortBody.*;

final class IterableMaterializationProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-iterable-materialization.tsv";
    private static final String OWNER = LanguageRuntime.ITERABLE;
    private static final String COMPANION = IterableCompanionProduct.OWNER;
    private static final String ACCESSOR = "$ceylon$language$Iterable$impl";
    private static final String ACCESS = "()Lceylon/language/Iterable$impl;";
    private static final String NATIVE = "language/runtime/ceylon/language/";
    private static final String SEQUENCE = "Lceylon/language/Sequence;";
    private static final String SEQUENCE_OWNER = LanguageRuntime.SEQUENCE;
    private static final String SEQUENCE_COMPANION = "ceylon.language.Sequence$impl";
    private static final String SEQUENCE_ACCESSOR = "$ceylon$language$Sequence$impl";
    private static final String SEQUENCE_ACCESS = "()Lceylon/language/Sequence$impl;";
    private static final String SORT = "(" + CALLABLE + ")" + SEQUENTIAL;
    private static final String NONEMPTY_SORT = "(" + CALLABLE + ")" + SEQUENCE;
    static final Slot SORT_ENTRY = new Slot(OWNER, "sort", SORT);
    static final Slot SORT_BOUNDARY = new Slot(OWNER, "$sort$checked$", "(" + ITERABLE + TYPE + TYPE + CALLABLE + ")" + SEQUENTIAL);
    private static final Slot SORT_BODY = new Slot(OWNER, "$sort$body$", SORT_BOUNDARY.descriptor());
    private static final Slot SORT_COMPANION = new Slot(COMPANION, "sort", SORT);
    private static final Slot SEQUENCE_BODY = new Slot(SEQUENCE_OWNER, "$sort$sequenceBody$", "(" + ITERABLE + TYPE + CALLABLE + ")" + SEQUENCE);
    static final Slot SEQUENCE_SORT = new Slot(SEQUENCE_OWNER, "sort", NONEMPTY_SORT);
    private static final Slot SEQUENCE_SORT_COMPANION = new Slot(SEQUENCE_COMPANION, "sort", NONEMPTY_SORT);
    private static final Slot SEQUENCE_CONSTRUCTOR = new Slot(SEQUENCE_COMPANION, "<init>", "(" + TYPE + SEQUENCE + ")V");
    private static final Slot ARRAY_CLONE = new Slot(ARRAY, "$clone", "()" + ARRAY_TYPE);
    private static final String JAVA_STRING = "Ljava/lang/String;";
    private static final String PARTITION = "(J)" + ITERABLE;
    static final Slot PARTITION_ENTRY = new Slot(OWNER, "partition", PARTITION);
    static final Slot PARTITION_BOUNDARY = new Slot(OWNER, "$partition$checked$", "(" + ITERABLE + TYPE + TYPE + "J)" + ITERABLE);
    private static final Slot PARTITION_BODY = new Slot(OWNER, "$partition$body$", PARTITION_BOUNDARY.descriptor());
    private static final Slot PARTITION_COMPANION = new Slot(COMPANION, "partition", PARTITION);
    private static final Slot STRING_PARTITION = new Slot(LanguageRuntime.STRING, "partition", "(" + JAVA_STRING + "J)" + ITERABLE);
    static final Slot STRING_SORT = new Slot(LanguageRuntime.STRING, "sort", "(" + JAVA_STRING + CALLABLE + ")" + SEQUENTIAL);
    private static final List<String> NATIVE_OWNERS = List.of("Array", "String", "Tuple");
    private static final String CHUNKS = "Iterable<? extends Sequence<? extends Element>, ? extends java.lang.Object>";
    private final List<String> receipts = new ArrayList<>();
    private final List<Slot> partitionNatives = new ArrayList<>();
    private String tuple;

    static IterableMaterializationProduct emit(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companion, Map<String, String> generated, NativeSourceInventory inventory,
            List<byte[]> inputs, TypeDeclaration iterable) throws IOException {
        var product = new IterableMaterializationProduct();
        var partition = (Tree.MethodDefinition) checked(allocation, iterable, "partition");
        product.partition(allocation, source, companion, generated, partition);
        var sort = (Tree.MethodDefinition) checked(allocation, iterable, "sort");
        product.iterableSort(allocation, source, companion, generated, sort);
        var sequence = model(allocation, "Sequence");
        var sequenceSort = (Tree.MethodDefinition) checked(allocation, sequence, "sort");
        product.sequenceSort(allocation, generated, sequence, sequenceSort);
        for (int index = 0; index < NATIVE_OWNERS.size(); index++) {
            var name = NATIVE_OWNERS.get(index);
            var nativeSource = inventory.requireEntry(NATIVE + name + ".java");
            var owner = model(allocation, name);
            var raw = inputs.get(index);
            var slot = new Slot("ceylon.language." + name, "partition", PARTITION);
            int first = switch (name) { case "Array" -> 3014; case "String" -> 3282; default -> 1250; };
            int last = switch (name) { case "Array" -> 3018; case "String" -> 3285; default -> 1255; };
            var instance = product.span(allocation, partition, owner, slot, nativeSource, raw, first, last).stripLeading();
            product.partitionNatives.add(slot);
            var members = instance + product.nativeSort(allocation, sort, sequenceSort, owner, nativeSource, raw, name);
            if (name.equals("String")) members += product.span(allocation, partition, owner, STRING_PARTITION, nativeSource, raw, 3011, 3015);
            if (name.equals("Tuple")) product.tuple = members;
            else {
                var output = members;
                generated.compute("ceylon/language/" + name + ".java", (path, java) -> {
                    if (name.equals("Array")) {
                        java = java.replace("import java.util.Arrays;", "import java.util.Arrays;\nimport java.util.Collections;\nimport java.util.Comparator;")
                                .replace("import org.eclipse.ceylon.compiler.java.metadata.Ignore;",
                                        "import org.eclipse.ceylon.compiler.java.metadata.Ignore;\nimport org.eclipse.ceylon.compiler.java.metadata.FunctionalParameter;");
                        java = AppliedInterfaceGraph.replace(java, "var definite = element.withoutNull();", """
                                var definite = element.withoutNull();
                                            if (definite instanceof TypeDescriptor.Class scalar && scalar.arguments().isEmpty()) {
                                                java.lang.Class<?> klass = scalar.getKlass();
                                                if (klass == String.class || element.containsNull() &&
                                                        (klass == Character.class || klass == Float.class || klass == Byte.class || klass == Boolean.class))
                                                    return klass;
                                            }""");
                    }
                    return IterableViewProduct.append(java, output);
                });
            }
        }
        var indexes = (Tree.MethodDeclaration) checked(allocation, iterable, "indexes");
        var range = (TypeDeclaration) indexes.getUnit().getLanguageModuleDeclaration("Range");
        var integerRange = range.appliedType(null, List.of(indexes.getUnit().getIntegerType()));
        if (!(indexes.getSpecifierExpression().getExpression().getTerm() instanceof Tree.SegmentOp segment)
                || !segment.getTypeModel().isSubtypeOf(indexes.getDeclarationModel().getType())
                || !integerRange.isSubtypeOf(indexes.getDeclarationModel().getType()))
            throw new IllegalStateException("Missing original checked indexes Range segment");
        allocation.unsupportedBody(indexes, OWNER, "checked public Range/Measure segment result and native factory are unavailable");
        return product;
    }

    private void iterableSort(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companion, Map<String, String> generated, Tree.MethodDefinition syntax) {
        allocation.contribution(syntax, SORT_ENTRY, "checked-sort-default");
        allocation.requireBody(source, syntax, SORT_ENTRY);
        derived(allocation, source, syntax, SORT_BODY, "receiver-explicit-sort");
        derived(allocation, source, syntax, SORT_BOUNDARY, "checked-sort-boundary");
        derived(allocation, companion, syntax, SORT_COMPANION, "checked-sort-companion");
        row("checked-boundary", SOURCE, syntax, SORT_BOUNDARY, SORT_ENTRY.symbol());
        allocation.checkDerivedInvocation(SORT_ENTRY, SORT_BODY, Opcode.INVOKESTATIC);
        allocation.requireSourceCall(companion, SORT_COMPANION, SORT_BODY, source.path(), Opcode.INVOKESTATIC);
        var lowered = CheckedSortBody.lower(syntax, SORT_BODY, false);
        for (var call : lowered.calls()) bind(allocation, SOURCE, call);
        var body = JavaEmitter.emitCheckedDefault(lowered.body(), "static <Element> Sequential " + SORT_BODY.member()
                + "(Iterable<Element,?> $receiver, TypeDescriptor $element, TypeDescriptor $absence, Callable<? extends Comparison> $comparing)");
        var members = """
                    @SuppressWarnings("unchecked")
                    default Sequential<? extends Element> sort(Callable<? extends Comparison> comparing) {
                        return $sort$body$(this, $viewElementType$(), Iterable$ViewBinding.absence(this), comparing);
                    }

                    static <Element,Absent> Sequential<? extends Element> $sort$checked$(Iterable<Element,Absent> receiver,
                            TypeDescriptor element, TypeDescriptor absent, Callable<? extends Comparison> comparing) {
                        return Iterable$ViewBinding.call(receiver, element, absent, () -> receiver.sort(comparing));
                    }
                """;
        generated.compute(source.path(), (path, java) -> AppliedInterfaceGraph.replace(java,
                "}\n\nfinal class Iterable$SizePredicate", members + body + "}\n\nfinal class Iterable$SizePredicate"));
    }

    private void sequenceSort(CheckedRuntimeAllocation allocation, Map<String, String> generated,
            TypeDeclaration owner, Tree.MethodDefinition syntax) throws IOException {
        var source = allocation.adoptSource(owner);
        var root = allocation.graph().root(owner).syntax();
        for (var inner : List.of("Subsequence", "Reverse", "Reverse$Cursor"))
            allocation.useAnchoredOwner(root, SEQUENCE_OWNER + "$" + inner, source);
        var companion = allocation.reserveDerivedSource(owner, SEQUENCE_COMPANION);
        derived(allocation, companion, root, SEQUENCE_CONSTRUCTOR, "checked-sequence-companion-constructor");
        derived(allocation, companion, syntax, SEQUENCE_SORT_COMPANION, "checked-sequence-sort-companion");
        derived(allocation, source, syntax, SEQUENCE_BODY, "receiver-explicit-sequence-sort");
        derived(allocation, source, root, new Slot(SEQUENCE_OWNER, SEQUENCE_ACCESSOR, SEQUENCE_ACCESS), "derived-sequence-companion-accessor");
        allocation.contribution(syntax, SEQUENCE_SORT, "checked-nonempty-sort-default");
        allocation.requireBody(source, syntax, SEQUENCE_SORT);
        row("checked", "language/src/ceylon/language/Sequence.ceylon", syntax, SEQUENCE_SORT, SEQUENCE_BODY.symbol());
        allocation.requireSourceCall(companion, SEQUENCE_SORT_COMPANION, SEQUENCE_BODY, source.path(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(SEQUENCE_SORT, SEQUENCE_BODY, Opcode.INVOKESTATIC);
        var lowered = CheckedSortBody.lower(syntax, SEQUENCE_BODY, true);
        for (var call : lowered.calls()) bind(allocation, "language/src/ceylon/language/Sequence.ceylon", call);
        var body = JavaEmitter.emitCheckedDefault(lowered.body(), "static <Element> Sequence<? extends Element> " + SEQUENCE_BODY.member()
                + "(Iterable<Element,?> $receiver, TypeDescriptor $element, Callable<? extends Comparison> $comparing)");
        var members = """
                    @SuppressWarnings("unchecked")
                    default Sequence<? extends Element> sort(Callable<? extends Comparison> comparing) {
                        return $sort$sequenceBody$((Iterable<Element,?>) this, $getType$().arguments().getFirst(), comparing);
                    }

                    default Sequence$impl<? extends Element> $ceylon$language$Sequence$impl() {
                        return new Sequence$impl<>(this.$getType$().arguments().getFirst(), this);
                    }
                """;
        allocation.define(source, IterableViewProduct.append(generated.remove(source.path()), members + body));
        allocation.define(companion, """
                package ceylon.language;

                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public final class Sequence$impl<Element> {
                    private final TypeDescriptor $reifiedElement;
                    private final Sequence<Element> $this;

                    public Sequence$impl(TypeDescriptor element, Sequence<Element> receiver) {
                        $reifiedElement = element;
                        $this = receiver;
                    }

                    @SuppressWarnings("unchecked")
                    public Sequence<? extends Element> sort(Callable<? extends Comparison> comparing) {
                        return Sequence.$sort$sequenceBody$((Iterable<Element,?>) $this, $reifiedElement, comparing);
                    }
                }
                """);
        var spans = "org/eclipse/ceylon/fenix/runtime/SequenceSpans.java";
        var explicit = """
                    @Override public Sequence<? extends Element> sort(ceylon.language.Callable<? extends ceylon.language.Comparison> comparing) {
                        return Sequence.super.sort(comparing);
                    }
                """;
        // The established JVM hierarchy has an independently invariant Iterable Absent on each owner.
        generated.compute(spans, (path, java) -> AppliedInterfaceGraph.replace(java,
                "extends Sequence<Element>, Iterable<Element, Null> {", "extends Sequence<Element>, Iterable<Element, Null> {\n"
                        + explicit.replace("@Override public", "@Override public default")));
        generated.compute("ceylon/language/Singleton.java", (path, java) -> IterableViewProduct.append(java, explicit));
    }

    private String nativeSort(CheckedRuntimeAllocation allocation, Node sort, Node sequenceSort, TypeDeclaration owner,
            NativeSourceInventory.Entry input, byte[] raw, String name) throws IOException {
        var binary = "ceylon.language." + name;
        var entry = new Slot(binary, "sort", name.equals("Tuple") ? NONEMPTY_SORT : SORT);
        if (name.equals("String")) return span(allocation, sort, owner, entry, input, raw, 3319, 3322)
                + span(allocation, sort, owner, STRING_SORT, input, raw, 2429, 2438);
        if (name.equals("Tuple")) {
            var accessor = new Slot(binary, SEQUENCE_ACCESSOR, SEQUENCE_ACCESS);
            return span(allocation, sequenceSort, owner, accessor, input, raw, 1352, 1356)
                    + span(allocation, sequenceSort, owner, entry, input, raw, 1477, 1480);
        }
        var nativeSort = nativeSite(allocation, owner, "sort");
        var nativeInPlace = nativeSite(allocation, owner, "sortInPlace");
        var nativeClone = nativeSite(allocation, owner, "clone");
        allocation.checkDerivedInvocation(entry, EMPTY, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(entry, ARRAY_CLONE, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(entry, IN_PLACE, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(entry, SNAPSHOT, Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(ARRAY_CLONE, new Slot(ARRAY, "copyArray", "()" + OBJECT), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(ARRAY_CLONE, new Slot(ARRAY, "<init>", "(" + TYPE + OBJECT + ")V"), Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(IN_PLACE, new Slot("java.util.Collections", "sort", "(Ljava/util/List;Ljava/util/Comparator;)V"), Opcode.INVOKESTATIC);
        var list = ARRAY + "$2";
        var comparator = ARRAY + "$3";
        for (var derived : List.of(list, comparator))
            allocation.claimAnonymous(nativeInPlace, derived);
        for (var accessor : List.of(new Slot(list, "get", "(I)" + OBJECT), new Slot(list, "toArray", "()[Ljava/lang/Object;")))
            allocation.checkDerivedInvocation(accessor, new Slot(ARRAY, "unsafeItem", "(I)" + OBJECT), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(new Slot(list, "set", "(I" + OBJECT + ")" + OBJECT),
                new Slot(ARRAY, "set", "(J" + OBJECT + ")" + OBJECT), Opcode.INVOKEVIRTUAL);
        var compare = new Slot(comparator, "compare", "(" + OBJECT + OBJECT + ")I");
        allocation.checkDerivedInvocation(compare, new Slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + OBJECT + ")" + OBJECT), Opcode.INVOKEINTERFACE);
        for (var variant : List.of("larger", "smaller"))
            allocation.checkDerivedInvocation(compare, new Slot("ceylon.language." + variant + "_", "get_", "()Lceylon/language/" + variant + "_;"), Opcode.INVOKESTATIC);
        return span(allocation, nativeSort, owner, entry, input, raw, 1926, 1939)
                + span(allocation, nativeInPlace, owner, IN_PLACE, input, raw, 2423, 2473)
                + span(allocation, nativeClone, owner, ARRAY_CLONE, input, raw, 1624, 1627)
                        .replace("    @Override\n", "");
    }

    private static Node nativeSite(CheckedRuntimeAllocation allocation, TypeDeclaration owner, String name) {
        return allocation.graph().sites(owner.getDirectMember(name, null, false)).stream()
                .filter(site -> site.declaration().isNative() && site.branch() != null)
                .findFirst()
                .orElseThrow().syntax();
    }

    private void partition(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companion, Map<String, String> generated, Tree.MethodDefinition syntax) {
        allocation.contribution(syntax, PARTITION_ENTRY, "checked-partition-default");
        allocation.requireBody(source, syntax, PARTITION_ENTRY);
        derived(allocation, source, syntax, PARTITION_BODY, "receiver-explicit-partition");
        derived(allocation, source, syntax, PARTITION_BOUNDARY, "checked-partition-boundary");
        derived(allocation, companion, syntax, PARTITION_COMPANION, "checked-partition-companion");
        row("checked-boundary", SOURCE, syntax, PARTITION_BOUNDARY, PARTITION_ENTRY.symbol());
        allocation.checkDerivedInvocation(PARTITION_ENTRY, PARTITION_BODY, Opcode.INVOKESTATIC);
        allocation.requireSourceCall(companion, PARTITION_COMPANION, PARTITION_BODY, source.path(), Opcode.INVOKESTATIC);
        var lowered = CheckedPredicateBody.lowerPartition(syntax, PARTITION_BODY);
        var members = new StringBuilder("""
                    @SuppressWarnings("unchecked")
                    default %1$s partition(long length) {
                        if (length <= 0) return $partition$body$(this, null, null, length);
                        return $partition$body$(this, $viewElementType$(), $viewAbsentType$(), length);
                    }

                    static <Element,Absent> %1$s $partition$checked$(Iterable<Element,Absent> receiver,
                            TypeDescriptor element, TypeDescriptor absent, long length) {
                        return Iterable$ViewBinding.call(receiver, element, absent, () -> receiver.partition(length));
                    }
                """.formatted(CHUNKS));
        members.append(JavaEmitter.emitCheckedDefault(lowered.body(), "static <Element> Iterable " + PARTITION_BODY.member()
                + "(Iterable<Element,?> $receiver, TypeDescriptor $elementType, TypeDescriptor $absence, long $length)"));
        var producers = new StringBuilder();
        for (var object : lowered.objects()) {
            var anchor = IterablePredicateProduct.scopeAnchor(allocation, syntax, object.syntax());
            allocation.claimAnchoredOwner(anchor, CheckedRuntimeAllocation.Writer.SHARED, object.name(), source.path());
            derived(allocation, source, anchor, object.constructor(), "checked-partition-capture");
            row("capture", SOURCE, object.syntax(), object.constructor(), "lexical checked producer");
            for (var member : object.methods()) {
                var origin = IterablePredicateProduct.scopeAnchor(allocation, anchor, member.syntax());
                allocation.contribution(origin, member.slot(), "checked-partition-refinement");
                allocation.requireBody(source, origin, member.slot());
                if (member.syntax() instanceof Tree.SpecifierStatement)
                    allocation.eraseRefinementRead(origin, member.syntax(), member.slot());
                row("refinement", SOURCE, member.syntax(), member.slot(), "checked object default");
            }
            producers.append(JavaEmitter.emitCheckedProducer(object));
        }
        for (var invoke : lowered.calls()) bind(allocation, SOURCE, invoke);
        generated.compute(source.path(), (path, java) -> AppliedInterfaceGraph.replace(java,
                "}\n\nfinal class Iterable$SizePredicate", members + "}\n\nfinal class Iterable$SizePredicate") + "\n" + producers);
    }

    private void bind(CheckedRuntimeAllocation allocation, String source, Call call) {
        var site = allocation.graph().expressionSite(call.syntax());
        if (site != null && allocation.graph().expressions(site).stream().anyMatch(edge -> edge.syntax() == call.syntax()
                && edge.target() == call.target())) {
            var verified = allocation.contributionCall(site.syntax(), call.syntax(), call.target(), call.caller(), call.callee(), call.opcode());
            if (call.syntax() instanceof Tree.InvocationExpression) allocation.eraseInvocationReads(verified);
        } else allocation.checkDerivedInvocation(call.caller(), call.callee(), call.opcode());
        row("invoke", source, call.syntax(), call.caller(), call.opcode() + " " + call.callee().symbol() + call.callee().descriptor());
    }

    private String span(CheckedRuntimeAllocation allocation, Node syntax, Declaration owner, Slot slot,
            NativeSourceInventory.Entry input, byte[] raw, int first, int last) throws IOException {
        allocation.contribution(syntax, slot, "native-materialization-refinement");
        allocation.requireNativeForwarder(syntax, owner, slot, input, raw, first, last);
        receipts.add(String.join("\t", "native", input.source(), first + "-" + last, slot.owner(), slot.member(),
                slot.descriptor(), input.sha256()) + "\n");
        return FloatArrayRuntimeProduct.select(new String(raw, StandardCharsets.UTF_8).lines().toList(), first, last);
    }

    static Node checked(CheckedRuntimeAllocation allocation, TypeDeclaration owner, String name) {
        return allocation.graph().sites(owner.getDirectMember(name, null, false)).stream()
                .filter(site -> site.executable()).findFirst().orElseThrow().syntax();
    }

    static TypeDeclaration model(CheckedRuntimeAllocation allocation, String name) {
        return (TypeDeclaration) allocation.graph().unit("language/src/ceylon/language/" + name + ".ceylon").unit()
                .compilationUnit().getDeclarations().getFirst().getDeclarationModel();
    }

    private void row(String kind, String source, Node syntax, Slot slot, String evidence) {
        receipts.add(String.join("\t", kind, source, syntax.getToken().getLine() + ":" + (syntax.getToken().getCharPositionInLine() + 1),
                slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }

    String tuple() { return tuple; }

    String companion(String java) {
        return IterableViewProduct.append(java, "    public " + CHUNKS + " partition(long length) { return Iterable."
                + PARTITION_BODY.member() + "($this, $reifiedElement, $reifiedAbsent, length); }\n"
                + "    public Sequential<? extends Element> sort(Callable<? extends Comparison> comparing) { return Iterable."
                + SORT_BODY.member() + "($this, $reifiedElement, $reifiedAbsent, comparing); }\n");
    }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        CompanionDispatchProof.verifyBound(classes, models, PARTITION_COMPANION, "partition",
                Set.of(PARTITION), PARTITION_BODY, 0, ITERABLE);
        IterableViewProduct.verifyBoundary(classes, models, PARTITION_BOUNDARY, PARTITION_ENTRY, "J", ITERABLE, 1);
        CompanionDispatchProof.verifyBound(classes, models, SORT_COMPANION, "sort",
                Set.of(SORT, NONEMPTY_SORT), SORT_BODY, 0, ITERABLE);
        CompanionDispatchProof.verifyBound(classes, models, SEQUENCE_SORT_COMPANION, "sort",
                Set.of(SORT, NONEMPTY_SORT), SEQUENCE_BODY, 0, SEQUENCE);
        IterableViewProduct.verifyBoundary(classes, models, SORT_BOUNDARY, SORT_ENTRY, CALLABLE, SEQUENTIAL, 1);
        for (var slot : partitionNatives) {
            CompanionDispatchProof.verifyRoute(classes, models, slot, List.of("load 0",
                    "INVOKEVIRTUAL " + slot.owner().replace('.', '/') + "." + ACCESSOR + ACCESS, "load 1",
                    "INVOKEVIRTUAL ceylon/language/Iterable$impl.partition" + PARTITION, "ARETURN"));
        }
        CompanionDispatchProof.verifyRoute(classes, models, STRING_PARTITION, List.of("load 0",
                "INVOKESTATIC ceylon/language/String.instance(" + JAVA_STRING + ")Lceylon/language/String;", "load 1",
                "INVOKEVIRTUAL ceylon/language/String.partition" + PARTITION, "ARETURN"));
        var tupleSort = new Slot(LanguageRuntime.TUPLE, "sort", NONEMPTY_SORT);
        CompanionDispatchProof.verifyRoute(classes, models, new Slot(LanguageRuntime.TUPLE, SEQUENCE_ACCESSOR, SEQUENCE_ACCESS), List.of(
                "NEW ceylon/language/Sequence$impl", "DUP", "load 0",
                CompanionDispatchProof.field("GETFIELD", LanguageRuntime.TUPLE, "$reifiedElement", TYPE), "load 0",
                "INVOKESPECIAL ceylon/language/Sequence$impl.<init>" + SEQUENCE_CONSTRUCTOR.descriptor(), "ARETURN"));
        CompanionDispatchProof.verifyRoute(classes, models, tupleSort, List.of("load 0",
                "INVOKEVIRTUAL ceylon/language/Tuple." + SEQUENCE_ACCESSOR + SEQUENCE_ACCESS, "load 1",
                "INVOKEVIRTUAL ceylon/language/Sequence$impl.sort" + NONEMPTY_SORT, "ARETURN"));
        CompanionDispatchProof.verifyRoute(classes, models, new Slot(LanguageRuntime.TUPLE, "sort", SORT), List.of("load 0", "load 1",
                "INVOKEVIRTUAL ceylon/language/Tuple.sort" + NONEMPTY_SORT, "ARETURN"));
        CompanionDispatchProof.verifyRoute(classes, models, new Slot(LanguageRuntime.STRING, "sort", SORT), List.of("load 0",
                "INVOKEVIRTUAL ceylon/language/String." + ACCESSOR + ACCESS, "load 1",
                "INVOKEVIRTUAL ceylon/language/Iterable$impl.sort" + SORT, "ARETURN"));
        for (var owner : List.of(ARRAY + "$2", ARRAY + "$3")) {
            var model = models.get(owner);
            var enclosing = model == null ? null : model.findAttribute(Attributes.enclosingMethod()).orElse(null);
            if (enclosing == null || !enclosing.enclosingClass().asInternalName().equals("ceylon/language/Array")
                    || enclosing.enclosingMethod().stream().noneMatch(method -> method.name().equalsString(IN_PLACE.member())
                            && method.type().equalsString(IN_PLACE.descriptor())))
                throw new IOException("Native array sort helper is outside the original method " + owner);
        }
        for (var owner : List.of("Range", "Measure", "measure_")) if (Files.exists(classes.resolve("ceylon/language/" + owner + ".class")))
            throw new IOException("Reassess the first missing indexes obligation against staged " + owner);
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tposition\towner\tmember\tdescriptor\tevidence\n" + String.join("", receipts));
    }
}
