package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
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
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** The receiver-explicit bodies shared by Iterable defaults and original native forwarders. */
final class IterableCompanionProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-iterable-companion.tsv";
    static final String OWNER = "ceylon.language.Iterable$impl";
    private static final String ITERABLE = LanguageRuntime.ITERABLE;
    private static final String STREAM = "Lceylon/language/Iterable;";
    private static final String TYPE = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String CALLABLE = "Lceylon/language/Callable;";
    private static final String MAP = "Lceylon/language/Map;";
    private static final String SEQUENCE = "Lceylon/language/Sequential;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String ACCESSOR = "$ceylon$language$Iterable$impl";
    private static final String ACCESS = "()Lceylon/language/Iterable$impl;";
    private static final Slot CONSTRUCTOR = new Slot(OWNER, "<init>", "(" + TYPE + TYPE + STREAM + ")V");
    private static final String RECEIVER = "Iterable<Element,Absent> receiver";
    private static final String NATIVE = "language/runtime/ceylon/language/";

    enum Operation {
        SEQUENCE("sequence", "sequence", "()" + IterableCompanionProduct.SEQUENCE, "()" + IterableCompanionProduct.SEQUENCE, null, null, null),
        MAP("map", "map", "(" + TYPE + CALLABLE + ")" + STREAM, "(" + TYPE + CALLABLE + ")" + STREAM,
                "default <Result> Iterable<Result, Absent> map(", "<Element,Absent,Result> Iterable<Result,Absent> %s(%s, TypeDescriptor resultType, Callable<? extends Result> collecting)",
                "resultType, collecting"),
        REDUCE("reduce", "reduce", "(" + TYPE + CALLABLE + ")" + OBJECT, "(" + TYPE + CALLABLE + ")" + OBJECT,
                "default <Result> java.lang.Object reduce(", "<Element,Absent,Result> java.lang.Object %s(%s, TypeDescriptor $reifiedResult, Callable<? extends Result> $v0, TypeDescriptor absent)",
                "$reifiedResult, $v0, null"),
        SKIP("skip", "skip", "(J)" + STREAM, "(J)" + STREAM, "default Iterable<Element, ?> skip(",
                "<Element,Absent> Iterable<Element,?> %s(%s, long skipping)", "skipping"),
        TAKE("take", "take", "(J)" + STREAM, "(J)" + STREAM, "default Iterable<Element, ?> take(",
                "<Element,Absent> Iterable<Element,?> %s(%s, long taking)", "taking"),
        COALESCED("coalesced", "getCoalesced", "()" + STREAM, "()" + STREAM, "default Iterable<? extends Element, ?> getCoalesced(",
                "<Element,Absent> Iterable<? extends Element,?> %s(%s)", ""),
        FOLLOW("follow", "follow", "(" + TYPE + TYPE + OBJECT + ")" + STREAM, "(" + TYPE + OBJECT + ")" + STREAM,
                "default <Other> Iterable<java.lang.Object, java.lang.Void> follow(", "<Element,Absent,Other> Iterable<java.lang.Object,java.lang.Void> %s(%s, TypeDescriptor element, TypeDescriptor other, Other head)",
                "element, other, head"),
        FREQUENCIES("frequencies", "frequencies", "(" + TYPE + ")" + IterableCompanionProduct.MAP, "()" + IterableCompanionProduct.MAP,
                "default Map<Element, Integer> frequencies(", "<Element,Absent> Map<Element,Integer> %s(%s, TypeDescriptor element)",
                "element"),
        SUMMARIZE("summarize", "summarize", "(" + TYPE + TYPE + TYPE + CALLABLE + CALLABLE + ")" + IterableCompanionProduct.MAP,
                "(" + TYPE + TYPE + CALLABLE + CALLABLE + ")" + IterableCompanionProduct.MAP,
                "default <Group,Result> Map<Group,Result> summarize(", "<Element,Absent,Group,Result> Map<Group,Result> %s(%s, TypeDescriptor element, TypeDescriptor group, TypeDescriptor result, Callable<? extends Group> grouping, Callable<? extends Result> accumulating)",
                "element, group, result, grouping, accumulating");

        final String checked;
        final String member;
        final String publicDescriptor;
        final String descriptor;
        final String marker;
        final String signature;
        final String arguments;

        Operation(String checked, String member, String publicDescriptor, String descriptor, String marker, String signature, String arguments) {
            this.checked = checked;
            this.member = member;
            this.publicDescriptor = publicDescriptor;
            this.descriptor = descriptor;
            this.marker = marker;
            this.signature = signature;
            this.arguments = arguments;
        }

        Slot implementation() {
            if (this == SEQUENCE) return new Slot(ITERABLE, "$sequence$default", "(" + TYPE + STREAM + ")" + IterableCompanionProduct.SEQUENCE);
            var signature = "(" + STREAM + publicDescriptor.substring(1);
            if (this == REDUCE) signature = signature.replace(")", TYPE + ")");
            return new Slot(ITERABLE, "$" + member + "$body$", signature);
        }

        Slot companion() { return new Slot(OWNER, member, descriptor); }
    }

    private record Forwarder(Operation operation, int line) {}
    private record NativeOwner(String simple, String element, String absent, int accessor, List<Forwarder> methods) {
        String binary() { return "ceylon.language." + simple; }
        String source() { return NATIVE + simple + ".java"; }
        String path() { return "ceylon/language/" + simple + ".java"; }
    }
    private record Span(int first, int last, String java) {}
    private static final List<NativeOwner> NATIVE_OWNERS = List.of(
            new NativeOwner("Array", "Element", "Null", 2890, List.of(
                    method(Operation.FOLLOW, 2918), method(Operation.SUMMARIZE, 2968),
                    method(Operation.MAP, 2999), method(Operation.FREQUENCIES, 3265))),
            new NativeOwner("String", "Character", "Null", 3167, List.of(
                    method(Operation.FOLLOW, 3201), method(Operation.SUMMARIZE, 3243),
                    method(Operation.MAP, 3269), method(Operation.SEQUENCE, 3306),
                    method(Operation.SKIP, 3311), method(Operation.TAKE, 3332), method(Operation.FREQUENCIES, 3561))),
            new NativeOwner("Tuple", "Element", "java.lang.Void", 1102, List.of(
                    method(Operation.FOLLOW, 1183), method(Operation.COALESCED, 1188),
                    method(Operation.MAP, 1229), method(Operation.REDUCE, 1267),
                    method(Operation.SKIP, 1283), method(Operation.TAKE, 1302),
                    method(Operation.SUMMARIZE, 1504), method(Operation.FREQUENCIES, 1522))));
    private final List<String> rows = new ArrayList<>();
    private String tupleMembers;
    private IterablePredicateProduct predicates;
    private IterableViewProduct views;
    private IterableNestedProduct nested;
    private IterableAccumulatorProduct accumulators;
    private IterableTableProduct tables;
    private IterableMaterializationProduct materialization;
    private PublicRangeProduct ranges;

    private static Forwarder method(Operation operation, int line) { return new Forwarder(operation, line); }

    static IterableCompanionProduct emit(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Map<String, String> generated, NativeSourceInventory inventory, List<byte[]> input,
            org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan checkedRanges) throws IOException {
        var product = new IterableCompanionProduct();
        var iterable = sourceModel(allocation, "Iterable");
        var root = allocation.graph().root(iterable).syntax();
        var companion = allocation.reserveDerivedSource(iterable, OWNER);
        allocation.contribution(root, CONSTRUCTOR, "derived-iterable-companion-constructor");
        allocation.requireDerived(root, CONSTRUCTOR);
        allocation.requireSlot(companion, CONSTRUCTOR);
        var sites = new java.util.EnumMap<Operation, CheckedDeclarationGraph.Site>(Operation.class);
        for (var operation : Operation.values()) {
            var member = iterable.getDirectMember(operation.checked, null, false);
            var site = allocation.graph().sites(member).stream().filter(CheckedDeclarationGraph.Site::executable)
                    .findFirst().orElseThrow();
            sites.put(operation, site);
            var body = operation.implementation();
            var slot = operation.companion();
            if (operation != Operation.SEQUENCE) {
                if (operation != Operation.REDUCE) {
                    allocation.contribution(site.syntax(), body, "derived-receiver-explicit-body");
                    allocation.requireDerived(site.syntax(), body);
                }
                allocation.checkDerivedInvocation(new Slot(ITERABLE, operation.member, operation.publicDescriptor),
                        body, Opcode.INVOKESTATIC);
                generated.compute(source.path(), (path, java) -> moveBody(java, operation));
            }
            allocation.requireSlot(source, body);
            allocation.contribution(site.syntax(), slot, "derived-iterable-companion-method");
            allocation.requireDerived(site.syntax(), slot);
            allocation.requireSlot(companion, slot);
            allocation.requireSourceCall(companion, slot, body, source.path(), Opcode.INVOKESTATIC);
            product.row("body-entry", site.location(), "", slot, body.symbol() + body.descriptor());
        }
        for (int i = 0; i < NATIVE_OWNERS.size(); i++)
            product.nativeOwner(allocation, generated, inventory, NATIVE_OWNERS.get(i), input.get(i), iterable, sites);
        product.predicates = IterablePredicateProduct.emit(allocation, source, companion, generated, inventory, input, iterable);
        product.views = IterableViewProduct.emit(allocation, source, companion, generated, inventory, input, iterable);
        product.nested = IterableNestedProduct.emit(allocation, source, companion, generated, inventory, input, iterable);
        product.accumulators = IterableAccumulatorProduct.emit(allocation, source, companion, generated, inventory, input, iterable);
        product.tables = IterableTableProduct.emit(allocation, source, companion, generated, inventory, input, iterable);
        product.ranges = new PublicRangeProduct(allocation, checkedRanges);
        product.ranges.iterable(source, companion, generated, iterable);
        product.materialization = IterableMaterializationProduct.emit(allocation, source, companion, generated, inventory, input, iterable, product.ranges);
        product.ranges.nativeOwners(generated, inventory, input);
        product.tupleMembers += product.predicates.tuple() + product.views.tuple() + product.nested.tuple()
                + product.accumulators.tuple() + product.tables.tuple() + product.materialization.tuple() + product.ranges.tuple();
        allocation.define(companion, product.ranges.iterableCompanion(product.materialization.companion(product.tables.companion(product.accumulators.companion(
                product.nested.companion(product.views.companion(product.predicates.companion(COMPANION))))))));
        return product;
    }

    private static TypeDeclaration sourceModel(CheckedRuntimeAllocation allocation, String simple) {
        return (TypeDeclaration) allocation.graph().unit("language/src/ceylon/language/" + simple + ".ceylon").unit()
                .compilationUnit().getDeclarations().getFirst().getDeclarationModel();
    }

    private static String moveBody(String java, Operation operation) {
        var begin = java.indexOf(operation.marker);
        var open = begin < 0 ? -1 : java.indexOf(") {", begin);
        if (open < 0) throw new IllegalStateException("Missing selected Iterable body " + operation.checked);
        open += 2;
        var close = switch (operation) {
            case COALESCED -> java.indexOf('}', open);
            case REDUCE -> {
                var boundary = java.indexOf("\n}\ndefault Element find(", open);
                yield boundary < 0 ? -1 : boundary + 1;
            }
            default -> {
                var boundary = java.indexOf("\n    }", open);
                yield boundary < 0 ? -1 : boundary + 5;
            }
        };
        if (close < 0) throw new IllegalStateException("Missing selected Iterable body end " + operation.checked);
        var body = java.substring(open + 1, close);
        body = switch (operation) {
            case FREQUENCIES -> AppliedInterfaceGraph.replace(body, "getCoalesced().summarize", "receiver.getCoalesced().summarize");
            case REDUCE -> AppliedInterfaceGraph.replace(body.replace("(this)", "(receiver)"),
                    "(receiver).$allowsEmptyReduction$()",
                    "(absent == null ? receiver.$allowsEmptyReduction$() : absent.equals(Null.$TypeDescriptor$))");
            default -> body.replace("this", "receiver");
        };
        var helper = operation.implementation().member();
        var arguments = operation.arguments.isEmpty() ? "" : ", " + operation.arguments;
        return java.substring(0, open + 1) + "\n        return " + helper + "(this" + arguments + ");\n    }\n\n"
                + "    static " + operation.signature.formatted(helper, RECEIVER) + " {" + body + "}"
                + java.substring(close + 1);
    }

    private void nativeOwner(CheckedRuntimeAllocation allocation, Map<String, String> generated, NativeSourceInventory inventory,
            NativeOwner owner, byte[] input, TypeDeclaration iterable, Map<Operation, CheckedDeclarationGraph.Site> sites) throws IOException {
        var declaration = sourceModel(allocation, owner.simple());
        var view = declaration.getType().getSupertype(iterable);
        boolean tuple = owner.simple().equals("Tuple");
        if (view == null || !(tuple ? view.getTypeArgumentList().getLast().isNothing() : view.getTypeArgumentList().getLast().isNull()))
            throw new IOException("Missing checked Iterable view of " + owner.binary());
        var upstream = inventory.requireEntry(owner.source());
        if (!NativeNumbers.digest(input).equals(upstream.sha256()))
            throw new IOException("Pinned language source mismatch: " + owner.source());
        allocation.useContributionOwner(declaration, owner.binary(), owner.path());
        var lines = new String(input, StandardCharsets.UTF_8).lines().toList();
        var accessor = span(lines, owner.accessor());
        var root = allocation.graph().root(declaration).syntax();
        var accessorSlot = new Slot(owner.binary(), ACCESSOR, ACCESS);
        allocation.contribution(root, accessorSlot, "derived-native-iterable-accessor");
        allocation.requireNativeForwarder(root, declaration, accessorSlot, upstream, input, accessor.first(), accessor.last());
        allocation.checkDerivedInvocation(accessorSlot, CONSTRUCTOR, Opcode.INVOKESPECIAL);
        var members = new StringBuilder(accessor.java()
                .replace("@Override @Ignore", "@Ignore")
                .replace("Iterable$impl<? extends " + owner.element() + ", ? extends java.lang.Object>",
                        "Iterable$impl<" + owner.element() + ", " + owner.absent() + ">")
                .replaceAll("Iterable\\$impl<" + owner.element() + ",\\s*java.lang.Object>",
                        java.util.regex.Matcher.quoteReplacement("Iterable$impl<" + owner.element() + ", " + owner.absent() + ">"))
                .replace("NothingType", "TypeDescriptor.NothingType")).append('\n');
        row("native-accessor", upstream.source(), upstream.sha256(), accessorSlot, accessor.first() + "-" + accessor.last());
        for (var route : owner.methods()) {
            var operation = route.operation();
            var span = span(lines, route.line());
            if (!lines.get(route.line() - 1).strip().startsWith("return " + ACCESSOR + "()." + operation.member + "("))
                throw new IOException("Missing pinned " + owner.simple() + " forwarding statement at " + route.line());
            var java = span.java();
            java = switch (operation) {
                case MAP -> java.replace("Iterable<? extends Result, ? extends java.lang.Object>", "Iterable<Result, " + owner.absent() + ">");
                case TAKE, SKIP -> java.replace("Iterable<? extends " + owner.element() + ", ? extends java.lang.Object>",
                        "Iterable<" + owner.element() + ", ?>");
                case FOLLOW, FREQUENCIES, SUMMARIZE -> java.replace("@Override @Ignore", "@Ignore");
                default -> java;
            };
            members.append(java).append('\n');
            var from = new Slot(owner.binary(), operation.member, operation.descriptor);
            var syntax = sites.get(operation).syntax();
            allocation.contribution(syntax, from, "derived-native-iterable-forwarder");
            allocation.requireNativeForwarder(syntax, declaration, from, upstream, input, span.first(), span.last());
            allocation.checkDerivedInvocation(from, accessorSlot, Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(from, operation.companion(), Opcode.INVOKEVIRTUAL);
            row("native-forwarder", upstream.source(), upstream.sha256(), from, span.first() + "-" + span.last());
        }
        if (tuple) {
            tupleMembers = members.append("""
                    @Override public boolean shorterThan(long length) { return Sequence.super.shorterThan(length); }
                    @Override public TypeDescriptor $iterableAbsentType$() { return TypeDescriptor.NothingType; }
                    """).toString();
        } else {
            generated.compute(owner.path(), (path, java) -> append(java, members));
        }
    }

    byte[] tuple(byte[] bytes) {
        var java = AppliedInterfaceGraph.replace(new String(bytes, StandardCharsets.UTF_8),
                "implements Sequence<Element>, ReifiedType",
                "implements Sequence<Element>, Iterable<Element,java.lang.Void>, ReifiedType");
        return append(java, tupleMembers).getBytes(StandardCharsets.UTF_8);
    }

    String mappedItems(String map) { return tables.map(map); }

    void finalizeRangeInterfaces(Map<String,String> generated) throws IOException {
        ranges.sequential(generated);
    }

    private static String append(String java, CharSequence members) {
        return java.substring(0, java.lastIndexOf('}')) + "\n" + members + "}\n";
    }

    private static Span span(List<String> lines, int line) throws IOException {
        int start = line - 1;
        while (start >= Math.max(0, line - 8) && !lines.get(start).strip().equals("@Override @Ignore")) start--;
        int end = line - 1;
        while (end < Math.min(lines.size(), line + 8) && !lines.get(end).equals("    }")) end++;
        if (start < Math.max(0, line - 8) || end >= Math.min(lines.size(), line + 8))
            throw new IOException("Missing pinned native method span at " + line);
        return new Span(start + 1, end + 1, String.join("\n", lines.subList(start, end + 1)) + "\n");
    }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        for (var operation : Operation.values())
            CompanionDispatchProof.verifyBound(classes, models, operation.companion(), operation.member,
                    Set.copyOf(List.of(operation.publicDescriptor, operation.descriptor)), operation.implementation(),
                    operation == Operation.SEQUENCE ? 1 : 0, STREAM);
        Files.writeString(classes.resolve(RECORD), "kind\tsource\traw_sha256\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows), StandardCharsets.UTF_8);
        predicates.record(classes);
        views.record(classes);
        nested.record(classes);
        accumulators.record(classes);
        tables.record(classes);
        materialization.record(classes);
        ranges.record(classes);
    }

    static void verifyBodyEntry(Path classes, Map<String, ClassModel> models, Slot entry, String member,
            String publicDescriptor, String nativeDescriptor) throws IOException {
        CompanionDispatchProof.verify(classes, models, entry, member, Set.copyOf(List.of(publicDescriptor, nativeDescriptor)));
    }

    private void row(String kind, String path, String sha, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, path, sha, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }

    private static final String COMPANION = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            @SuppressWarnings("unchecked")
            public final class Iterable$impl<Element,Absent> {
                private final TypeDescriptor $reifiedElement;
                private final TypeDescriptor $reifiedAbsent;
                private final Iterable<Element,Absent> $this;

                public Iterable$impl(TypeDescriptor element, TypeDescriptor absent, Iterable<? extends Element,? extends Absent> receiver) {
                    this.$reifiedElement = element;
                    this.$reifiedAbsent = absent;
                    this.$this = (Iterable<Element,Absent>) receiver;
                }

                public Sequential<? extends Element> sequence() {
                    return Iterable.$sequence$default($reifiedElement, (Iterable<Element,Null>) (Iterable<?,?>) $this);
                }
                public <Result> Iterable<Result,Absent> map(TypeDescriptor result, Callable<? extends Result> collecting) {
                    return Iterable.$map$body$($this, result, collecting);
                }
                public <Result> java.lang.Object reduce(TypeDescriptor result, Callable<? extends Result> collecting) {
                    return Iterable.$reduce$body$($this, result, collecting, $reifiedAbsent);
                }
                public Iterable<Element,?> skip(long count) { return Iterable.$skip$body$($this, count); }
                public Iterable<Element,?> take(long count) { return Iterable.$take$body$($this, count); }
                public Iterable<? extends Element,?> getCoalesced() { return Iterable.$getCoalesced$body$($this); }
                public <Other> Iterable<java.lang.Object,java.lang.Void> follow(TypeDescriptor other, Other head) {
                    return Iterable.$follow$body$($this, $reifiedElement, other, head);
                }
                public Map<Element,Integer> frequencies() { return Iterable.$frequencies$body$($this, $reifiedElement); }
                public <Group,Result> Map<Group,Result> summarize(TypeDescriptor group, TypeDescriptor result,
                        Callable<? extends Group> grouping, Callable<? extends Result> accumulating) {
                    return Iterable.$summarize$body$($this, $reifiedElement, group, result, grouping, accumulating);
                }
            }
            """;
}
