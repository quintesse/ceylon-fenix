package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CompanionDispatchProof.field;
import static org.eclipse.ceylon.fenix.jvm.CompanionDispatchProof.verifyRoute;

final class SearchableListRuntimeProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-searchable-list.tsv";
    static final String OWNER = "ceylon.language.SearchableList";
    private static final String COMPANION = OWNER + "$impl";
    private static final String SOURCE = "language/src/ceylon/language/SearchableList.ceylon";
    private static final String LIST = "Lceylon/language/List;";
    private static final String RECEIVER = "Lceylon/language/SearchableList;";
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String CHARACTER = "Lceylon/language/Character;";
    private static final String TEXT = "Ljava/lang/String;";
    private static final String ACCESSOR = "$ceylon$language$SearchableList$impl";
    private static final String ELEMENT = "$searchableElement$";
    private static final String ACCESS = "()Lceylon/language/SearchableList$impl;";
    private static final String OCCURS = "(J" + OBJECT + ")Z";
    private static final String INCLUDES = "(J" + LIST + ")Z";
    private static final Slot OCCURS_BODY = new Slot(OWNER, "$occursAt$body$", "(" + RECEIVER + "J" + OBJECT + ")Z");
    private static final Slot INCLUDES_BODY = new Slot(OWNER, "$includesAt$body$", "(" + RECEIVER + "J" + LIST + DESCRIPTOR + ")Z");
    private static final Slot CONSTRUCTOR = new Slot(COMPANION, "<init>", "(" + DESCRIPTOR + RECEIVER + ")V");
    private static final Slot GET = new Slot(LanguageRuntime.LIST, "getFromFirst", "(J)" + OBJECT);
    private static final Slot SIZE = new Slot(LanguageRuntime.LIST, "getSize", "()J");
    private static final Slot ITERATOR = new Slot(LanguageRuntime.LIST, "iterator", "()Lceylon/language/Iterator;");
    private static final Slot NEXT = new Slot(LanguageRuntime.ITERATOR, "next", "()" + OBJECT);

    private static final String TYPE_HOLDER = "$TypeDescriptor$";

    private record NativeMember(int first, int last, Slot slot, Node syntax) {}
    private final CheckedRuntimeAllocation allocation;
    private final Tree.InterfaceDefinition checked;
    private final Tree.Declaration occurs;
    private final Tree.Declaration includes;
    private final SearchableListRangesProduct ranges;
    private final List<String> rows = new ArrayList<>();

    private SearchableListRuntimeProduct(CheckedRuntimeAllocation allocation) {
        this.allocation = allocation;
        checked = (Tree.InterfaceDefinition) allocation.graph().unit(SOURCE).unit().compilationUnit().getDeclarations().getFirst();
        occurs = checkedMethod("occursAt");
        includes = checkedMethod("includesAt");
        ranges = new SearchableListRangesProduct(allocation, checked, includes);
    }

    static SearchableListRuntimeProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated,
            NativeSourceInventory inventory, byte[] array, byte[] string, VerifiedLanguageSourceSet.Result selection,
            org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedMeasure checkedMeasure) throws IOException {
        if (!"71bd7c804b6b014347b682ada6cb8986312e94a254ccc67e9354c93fa2ced874".equals(selection.sourceDigests().get(SOURCE)))
            throw new IOException("Pinned language source mismatch: " + SOURCE);
        var result = new SearchableListRuntimeProduct(allocation);
        result.allocateChecked(selection, checkedMeasure);
        result.nativeArray(generated, inventory, array);
        result.nativeString(generated, inventory, string);
        result.ranges.nativeOwners(generated, inventory, array, string);
        return result;
    }

    private Tree.Declaration checkedMethod(String name) {
        var model = checked.getDeclarationModel().getDirectMember(name, null, false);
        return checked.getInterfaceBody().getStatements().stream().filter(Tree.Declaration.class::isInstance)
                .map(Tree.Declaration.class::cast).filter(member -> member.getDeclarationModel() == model).findFirst().orElseThrow();
    }

    private void allocateChecked(VerifiedLanguageSourceSet.Result selection,
            org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedMeasure checkedMeasure) throws IOException {
        var unit = checked.getUnit();
        var model = checked.getDeclarationModel();
        var element = model.getTypeParameters().getFirst().getType();
        var list = unit.getListDeclaration();
        if (!model.getType().getSupertype(list).isExactly(list.appliedType(null, List.of(element)))
                || !occurs.getDeclarationModel().isDefault() || !includes.getDeclarationModel().isDefault())
            throw new IOException("Unexpected checked SearchableList contracts");
        var source = allocation.reserveSource(model);
        allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.SHARED, OWNER, source.path());
        var companion = allocation.reserveDerivedSource(model, COMPANION);
        bind(companion, checked, CONSTRUCTOR, "derived-searchable-list-constructor");
        for (var body : List.of(OCCURS_BODY, INCLUDES_BODY)) {
            boolean matching = body.equals(OCCURS_BODY);
            var syntax = matching ? occurs : includes;
            var descriptor = matching ? OCCURS : INCLUDES;
            var name = syntax.getDeclarationModel().getName();
            var slot = new Slot(OWNER, name, descriptor);
            var entry = new Slot(COMPANION, name, descriptor);
            allocation.contribution(syntax, slot, "checked-searchable-list-default");
            allocation.requireBody(source, syntax, slot);
            bind(source, syntax, body, "derived-searchable-list-body");
            bind(companion, syntax, entry, "derived-searchable-list-companion-entry");
            allocation.requireSourceCall(source, slot, body, source.path(), Opcode.INVOKESTATIC);
            allocation.requireSourceCall(companion, entry, body, source.path(), Opcode.INVOKESTATIC);
            row("body-entry", allocation.graph().site(syntax).location(), "", entry, body.symbol() + body.descriptor());
        }
        var reads = scan(occurs);
        var traversal = scan(includes);
        if (reads.equalities().size() != 1 || traversal.assertions().size() != 1)
            throw new IOException("Unexpected equality or null assertion in checked SearchableList");
        var get = oneCall(reads, "getFromFirst", 1).getFirst();
        var getDeclaration = called(get);
        if (getDeclaration != list.getMember("getFromFirst", null, false))
            throw new IOException("SearchableList reads an unexpected indexed declaration");
        allocation.contributionCall(occurs, get, getDeclaration, OCCURS_BODY, GET, Opcode.INVOKEINTERFACE);
        var equality = reads.equalities().getFirst();
        allocation.contributionCall(occurs, equality, unit.getObjectDeclaration().getMember("equals", null, false),
                OCCURS_BODY, new Slot("java.lang.Object", "equals", "(" + OBJECT + ")Z"), Opcode.INVOKEVIRTUAL);
        for (var call : oneCall(traversal, "occursAt", 2)) {
            if (called(call) != occurs.getDeclarationModel()) throw new IOException("SearchableList loop loses checked occursAt");
            allocation.contributionCall(includes, call, called(call), INCLUDES_BODY,
                    new Slot(OWNER, "occursAt", OCCURS), Opcode.INVOKEINTERFACE);
        }
        var assertion = traversal.assertions().getFirst();
        var conditions = assertion.getConditionList().getConditions();
        if (conditions.size() != 1 || !(conditions.getFirst() instanceof Tree.IsCondition test)
                || !test.getType().getTypeModel().isExactly(element))
            throw new IOException("SearchableList assertion lost its actual Element");
        allocation.checkDerivedInvocation(OCCURS_BODY, SIZE, Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(INCLUDES_BODY, SIZE, Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(INCLUDES_BODY, ITERATOR, Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(INCLUDES_BODY, NEXT, Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(INCLUDES_BODY, new Slot("ceylon.language.finished_", "get_", "()Lceylon/language/Finished;"),
                Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(INCLUDES_BODY, new Slot(OWNER, ELEMENT, "()" + DESCRIPTOR), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(INCLUDES_BODY, new Slot(LanguageRuntime.TYPE_DESCRIPTOR, "containsNull", "()Z"), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(INCLUDES_BODY, new Slot("ceylon.language.AssertionError", "<init>", "(" + TEXT + ")V"), Opcode.INVOKESPECIAL);
        row("null-assertion", SOURCE, "", INCLUDES_BODY, Integer.toString(assertion.getToken().getLine()));
        ranges.allocate(selection, checkedMeasure, source, companion);
        allocation.define(source, ranges.face(FACE));
        allocation.define(companion, ranges.companion(IMPLEMENTATION));
    }

    private record CheckedUse(List<Tree.InvocationExpression> calls, List<Tree.EqualOp> equalities,
            List<Tree.Assertion> assertions) {}

    private static CheckedUse scan(Tree.Declaration declaration) {
        var use = new CheckedUse(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        declaration.visit(new Visitor() {
            @Override public void visit(Tree.InvocationExpression node) {
                use.calls().add(node);
                super.visit(node);
            }
            @Override public void visit(Tree.EqualOp node) {
                use.equalities().add(node);
                super.visit(node);
            }
            @Override public void visit(Tree.Assertion node) {
                use.assertions().add(node);
                super.visit(node);
            }
        });
        return use;
    }

    private static Declaration called(Tree.InvocationExpression call) {
        return ((Tree.StaticMemberOrTypeExpression) call.getPrimary()).getDeclaration();
    }

    private static List<Tree.InvocationExpression> oneCall(CheckedUse use, String method, int count) throws IOException {
        var calls = use.calls().stream().filter(call -> call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                && member.getDeclaration().getName().equals(method)).toList();
        if (calls.size() != count) throw new IOException("Unexpected checked SearchableList call count for " + method);
        return calls;
    }

    private void bind(CheckedRuntimeAllocation.SourceUnit unit, Node syntax, Slot slot, String role) {
        allocation.contribution(syntax, slot, role);
        allocation.requireDerived(syntax, slot);
        allocation.requireSlot(unit, slot);
    }

    private void nativeArray(Map<String, String> generated, NativeSourceInventory inventory, byte[] bytes) throws IOException {
        var owner = FloatArrayRuntimeProduct.OWNER;
        var path = owner.replace('.', '/') + ".java";
        var root = nativeRoot("Array", owner, path);
        var access = new Slot(owner, ACCESSOR, ACCESS);
        var find = new Slot(owner, "occursAt", OCCURS);
        var match = new Slot(owner, "includesAt", INCLUDES);
        var javaItem = new Slot(owner, "javaItemOccursAt", "(I" + OBJECT + ")Z");
        var input = nativeEntry(inventory, path, bytes);
        var raw = lines(bytes);
        var selected = generated.get(path);
        if (selected == null || selected.contains("stringArray") || selected.contains("JavaString")
                || selected.contains("CeylonString"))
            throw new IOException("Native Array storage no longer excludes unboxed Ceylon and Java String arms");
        var members = nativeSpan(input, bytes, raw, root, new NativeMember(3101, 3104, access, root)) + "\n"
                + nativeSpan(input, bytes, raw, root, new NativeMember(3244, 3248, match, includes)) + "\n"
                + nativeSpan(input, bytes, raw, root, new NativeMember(1316, 1344, find, occurs),
                        select(raw, 1340, 1341), "") + "\n"
                + nativeSpan(input, bytes, raw, root, new NativeMember(1346, 1395, javaItem, occurs),
                        select(raw, 1388, 1391), "");
        row("unreachable-storage", input.source(), input.sha256(), find, "1340-1341");
        row("unreachable-storage", input.source(), input.sha256(), javaItem, "1388-1391");
        allocation.checkDerivedInvocation(access, CONSTRUCTOR, Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(match, access, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(match, new Slot(COMPANION, "includesAt", INCLUDES), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(find, javaItem, Opcode.INVOKEVIRTUAL);
        for (var scalar : new java.util.TreeMap<>(Map.of("Integer", "J", "Float", "D", "Byte", "B", "Boolean", "Z", "Character", "I")).entrySet())
            allocation.checkDerivedInvocation(find, new Slot("ceylon.language." + scalar.getKey(), "equals",
                    "(" + scalar.getValue() + OBJECT + ")Z"), Opcode.INVOKESTATIC);
        append(generated, path, "Element", members, "$reifiedElement", root, owner);
    }

    private void nativeString(Map<String, String> generated, NativeSourceInventory inventory, byte[] bytes) throws IOException {
        var owner = LanguageRuntime.STRING;
        var path = owner.replace('.', '/') + ".java";
        var root = nativeRoot("String", owner, path);
        var access = new Slot(owner, ACCESSOR, ACCESS);
        var find = new Slot(owner, "occursAt", "(J" + CHARACTER + ")Z");
        var match = new Slot(owner, "includesAt", INCLUDES);
        var fastFind = new Slot(owner, "occursAt", "(" + TEXT + "JI)Z");
        var fastMatch = new Slot(owner, "includesAt", "(" + TEXT + "J" + LIST + ")Z");
        var input = nativeEntry(inventory, path, bytes);
        var raw = lines(bytes);
        var members = nativeSpan(input, bytes, raw, root, new NativeMember(3417, 3420, access, root)) + "\n"
                + nativeSpan(input, bytes, raw, root, new NativeMember(500, 519, fastFind, occurs)) + "\n"
                + nativeSpan(input, bytes, raw, root, new NativeMember(521, 526, find, occurs)) + "\n"
                + nativeSpan(input, bytes, raw, root, new NativeMember(679, 705, fastMatch, includes),
                        "return sublist.getEmpty();", "return string.getEmpty();") + "\n"
                + nativeSpan(input, bytes, raw, root, new NativeMember(707, 716, match, includes));
        var bridge = new Slot(owner, "occursAt", OCCURS);
        allocation.contribution(occurs, bridge, "derived-searchable-list-bridge");
        allocation.requireDerived(occurs, bridge);
        allocation.checkDerivedInvocation(bridge, find, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(find, fastFind, Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(access, CONSTRUCTOR, Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(match, access, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(match, new Slot(COMPANION, "includesAt", INCLUDES), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(match, fastMatch, Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(fastMatch, match, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(fastMatch, new Slot("java.lang.String", "regionMatches", "(I" + TEXT + "II)Z"), Opcode.INVOKEVIRTUAL);
        allocation.checkInheritedInvocation(fastMatch, new Slot(owner, "getEmpty", "()Z"),
                new Slot(LanguageRuntime.ITERABLE, "getEmpty", "()Z"), Opcode.INVOKEVIRTUAL);
        for (var slot : List.of(fastFind, fastMatch))
            allocation.checkDerivedInvocation(slot, new Slot("java.lang.String", "offsetByCodePoints", "(II)I"), Opcode.INVOKEVIRTUAL);
        append(generated, path, "Character", members, "Character.$TypeDescriptor$", root, owner);
    }

    private Tree.Declaration nativeRoot(String owner, String binary, String path) {
        var root = (Tree.Declaration) allocation.graph().unit("language/src/ceylon/language/" + owner + ".ceylon")
                .unit().compilationUnit().getDeclarations().getFirst();
        var type = (TypeDeclaration) root.getDeclarationModel();
        if (type.getType().getSupertype(checked.getDeclarationModel()) == null)
            throw new IllegalStateException("Missing checked SearchableList supertype of " + binary);
        allocation.useContributionOwner(type, binary, path);
        return root;
    }

    private NativeSourceInventory.Entry nativeEntry(NativeSourceInventory inventory, String path, byte[] bytes) throws IOException {
        var input = inventory.requireEntry("language/runtime/" + path);
        if (!NativeNumbers.digest(bytes).equals(input.sha256())) throw new IOException("Pinned language source mismatch: " + input.source());
        return input;
    }

    private static List<String> lines(byte[] bytes) { return new String(bytes, StandardCharsets.UTF_8).lines().toList(); }
    private static String select(List<String> lines, int first, int last) {
        return String.join("\n", lines.subList(first-1, last)) + "\n";
    }

    private String nativeSpan(NativeSourceInventory.Entry input, byte[] bytes, List<String> raw, Tree.Declaration root, NativeMember member) throws IOException {
        return nativeSpan(input, bytes, raw, root, member, null, null);
    }

    private String nativeSpan(NativeSourceInventory.Entry input, byte[] bytes, List<String> raw, Tree.Declaration root, NativeMember member,
            String original, String replacement) throws IOException {
        var slot = member.slot();
        var source = select(raw, member.first(), member.last());
        if (!source.contains(slot.member() + "(") || !source.stripTrailing().endsWith("}"))
            throw new IOException("Unexpected pinned SearchableList native span " + input.source() + ":" + member.first());
        if (original != null) source = AppliedInterfaceGraph.replace(source, original, replacement);
        allocation.contribution(member.syntax(), slot, "derived-searchable-list-native");
        allocation.requireNativeForwarder(member.syntax(), root.getDeclarationModel(), slot,
                input, bytes, member.first(), member.last());
        row("native-span", input.source(), input.sha256(), slot, member.first() + "-" + member.last());
        return source;
    }

    private void append(Map<String, String> generated, String path, String element, String members, String descriptor,
            Tree.Declaration root, String owner) {
        var slot = new Slot(owner, ELEMENT, "()" + DESCRIPTOR);
        allocation.contribution(root, slot, "derived-searchable-list-element-descriptor");
        allocation.requireDerived(root, slot);
        generated.compute(path, (ignored, previous) -> {
            var source = AppliedInterfaceGraph.replace(previous, "implements " + (element.equals("Character") ? "Category<java.lang.Object>, " : "")
                    + "List<" + element + ">,", "implements " + (element.equals("Character") ? "Category<java.lang.Object>, " : "")
                    + "SearchableList<" + element + ">,");
            if (owner.equals(FloatArrayRuntimeProduct.OWNER)) source = AppliedInterfaceGraph.replace(source,
                    "List.super.shorterThan(length)", "SearchableList.super.shorterThan(length)");
            return source.substring(0, source.lastIndexOf('}')) + "\n" + members
                    + "\n    @Override public TypeDescriptor " + ELEMENT + "() { return " + descriptor + "; }\n}\n";
        });
    }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        verifyRoutes(classes, models);
        CompanionDispatchProof.verifyBound(classes, models, new Slot(OWNER, "occursAt", OCCURS),
                "occursAt", Set.of(OCCURS), OCCURS_BODY, 0, RECEIVER);
        CompanionDispatchProof.verifyBound(classes, models, new Slot(OWNER, "includesAt", INCLUDES),
                "includesAt", Set.of(INCLUDES), INCLUDES_BODY, 0, RECEIVER);
        CompanionDispatchProof.verifyBound(classes, models, new Slot(COMPANION, "occursAt", OCCURS),
                "occursAt", Set.of(OCCURS), OCCURS_BODY, 0, RECEIVER);
        CompanionDispatchProof.verifyBound(classes, models, new Slot(COMPANION, "includesAt", INCLUDES),
                "includesAt", Set.of(INCLUDES), INCLUDES_BODY, 0, RECEIVER);
        ranges.record(classes);
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tsha256\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows), StandardCharsets.UTF_8);
    }

    private static void verifyRoutes(Path classes, Map<String, ClassModel> models) throws IOException {
        var companion = COMPANION.replace('.', '/');
        var construct = "INVOKESPECIAL " + companion + ".<init>" + CONSTRUCTOR.descriptor();
        var element = "$reifiedElement";
        verifyRoute(classes, models, CONSTRUCTOR, List.of("load 0", "INVOKESPECIAL java/lang/Object.<init>()V",
                "load 0", "load 1", field("PUTFIELD", COMPANION, element, DESCRIPTOR),
                "load 0", "load 2", field("PUTFIELD", COMPANION, "$this", RECEIVER), "RETURN"));
        var array = FloatArrayRuntimeProduct.OWNER;
        var text = LanguageRuntime.STRING;
        var descriptor = field("GETSTATIC", LanguageRuntime.CHARACTER, TYPE_HOLDER, DESCRIPTOR);
        verifyRoute(classes, models, new Slot(array, ACCESSOR, ACCESS), List.of("NEW " + companion, "DUP",
                "load 0", field("GETFIELD", array, element, DESCRIPTOR), "load 0", construct, "ARETURN"));
        verifyRoute(classes, models, new Slot(text, ACCESSOR, ACCESS),
                List.of("NEW " + companion, "DUP", descriptor, "load 0", construct, "ARETURN"));
        verifyRoute(classes, models, new Slot(array, "includesAt", INCLUDES), List.of("load 0",
                "INVOKEVIRTUAL ceylon/language/Array." + ACCESSOR + ACCESS, "load 1", "load 3",
                "INVOKEVIRTUAL " + companion + ".includesAt" + INCLUDES, "IRETURN"));
        var bridge = CheckedOrderingRuntimeProduct.verify(classes, models, new Slot(text, "occursAt", OCCURS));
        if (!bridge.flags().has(AccessFlag.BRIDGE) || !bridge.flags().has(AccessFlag.SYNTHETIC))
            throw new IOException("Missing javac String occursAt bridge");
        CompanionDispatchProof.verifyReceiverOperands(classes, models, INCLUDES_BODY, new Slot(OWNER, "occursAt", OCCURS),
                Opcode.INVOKEINTERFACE, 0, 2);
        var boxed = new Slot(text, "includesAt", INCLUDES);
        var fastDescriptor = "(" + TEXT + "J" + LIST + ")Z";
        var condition = List.of("load 3", "INSTANCEOF ceylon/language/String", "IFEQ");
        var boxedFallback = List.of("load 0", "INVOKEVIRTUAL ceylon/language/String." + ACCESSOR + ACCESS,
                "load 1", "load 3", "INVOKEVIRTUAL " + companion + ".includesAt" + INCLUDES, "IRETURN");
        CompanionDispatchProof.verifyBranchTail(classes, models, boxed, condition, boxedFallback);
        var factory = "INVOKESTATIC ceylon/language/String.instance(" + TEXT + ")Lceylon/language/String;";
        var staticFallback = List.of("load 0", factory, "load 1", "load 3",
                "INVOKEVIRTUAL ceylon/language/String.includesAt" + INCLUDES, "IRETURN");
        CompanionDispatchProof.verifyBranchTail(classes, models, new Slot(text, "includesAt", fastDescriptor), condition, staticFallback);
    }

    private void row(String kind, String origin, String sha, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, origin, sha, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }

    private static final String FACE = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            public interface SearchableList<Element> extends List<Element> {
                TypeDescriptor $searchableElement$();
                SearchableList$impl<Element> $ceylon$language$SearchableList$impl();

                default boolean occursAt(long index, Element element) {
                    return $occursAt$body$(this, index, element);
                }

                static <Element> boolean $occursAt$body$(SearchableList<Element> receiver, long index, Element element) {
                    List<Element> list = receiver;
                    var stored = list.getFromFirst(index);
                    if (element != null && stored != null) return stored.equals(element);
                    return 0 <= index && index < list.getSize() && element == null && stored == null;
                }

                default boolean includesAt(long index, List<? extends Element> sublist) {
                    return $includesAt$body$(this, index, sublist, null);
                }

                @SuppressWarnings("unchecked")
                static <Element> boolean $includesAt$body$(SearchableList<Element> receiver, long index,
                        List<? extends Element> sublist, TypeDescriptor elementType) {
                    List<Element> list = receiver;
                    if (index < 0 || index > list.getSize() - sublist.getSize()) return false;
                    var cursor = sublist.iterator();
                    long current = index;
                    for (java.lang.Object element; (element = cursor.next()) != finished_.get_(); current++) {
                        if (element != null) {
                            if (!receiver.occursAt(current, (Element) element)) return false;
                        } else {
                            var reified = elementType == null ? receiver.$searchableElement$() : elementType;
                            if (!reified.containsNull()) throw new AssertionError("Assertion failed: violated is Element null");
                            if (!receiver.occursAt(current, null)) return false;
                        }
                    }
                    return true;
                }
            }
            """;

    private static final String IMPLEMENTATION = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            public final class SearchableList$impl<Element> {
                private final TypeDescriptor $reifiedElement;
                private final SearchableList<Element> $this;

                public SearchableList$impl(TypeDescriptor element, SearchableList<Element> receiver) {
                    this.$reifiedElement = element;
                    this.$this = receiver;
                }

                public boolean occursAt(long index, Element element) {
                    return SearchableList.$occursAt$body$($this, index, element);
                }

                public boolean includesAt(long index, List<? extends Element> sublist) {
                    return SearchableList.$includesAt$body$($this, index, sublist, $reifiedElement);
                }
            }
            """;
}
