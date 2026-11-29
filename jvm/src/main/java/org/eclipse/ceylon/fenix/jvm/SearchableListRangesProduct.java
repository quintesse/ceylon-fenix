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
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CompanionDispatchProof.verifyRoute;

final class SearchableListRangesProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-searchable-list-ranges.tsv";
    private static final String OWNER = SearchableListRuntimeProduct.OWNER;
    private static final String COMPANION = OWNER + "$impl";
    private static final String RECEIVER = "Lceylon/language/SearchableList;";
    private static final String LIST = "Lceylon/language/List;";
    private static final String INT = "Lceylon/language/Integer;";
    private static final String TEXT = "Ljava/lang/String;";
    private static final String ACCESSOR = "$ceylon$language$SearchableList$impl";
    private static final String ACCESS = "()Lceylon/language/SearchableList$impl;";
    private static final Slot INDEXED = new Slot(OWNER, "includesAt", "(J" + LIST + ")Z");
    private static final Slot SIZE = new Slot(LanguageRuntime.LIST, "getSize", "()J");
    private static final Slot BOX = new Slot(LanguageRuntime.INTEGER, "instance", "(J)" + INT);

    private record Span(int first, int last) {}
    private record Method(String name, String result, Span arrayShort, Span arrayDefault, Span arrayFull,
            Span stringShort, Span stringDefault, Span stringBoxed, Span stringStaticShort, Span stringStaticFull) {
        String jvmType() { return result.equals("Z") ? "boolean" : "Integer"; }
        String descriptor() { return "(" + LIST + "J)" + result; }
        String shortDescriptor() { return "(" + LIST + ")" + result; }
        Slot full(String owner) { return new Slot(owner, name, descriptor()); }
        Slot shortCall(String owner) { return new Slot(owner, name, shortDescriptor()); }
        Slot supplier(String owner) { return new Slot(owner, name + "$from", "(" + LIST + ")J"); }
        Slot body() { return new Slot(OWNER, "$" + name + "$body$", "(" + RECEIVER + LIST + "J)" + result); }
        Slot staticFull() { return new Slot(LanguageRuntime.STRING, name, "(" + TEXT + LIST + "J)" + result); }
        Slot staticShort() { return new Slot(LanguageRuntime.STRING, name, "(" + TEXT + LIST + ")" + result); }
        boolean searches() { return result.equals(INT); }
    }

    private static final Method FIRST = new Method("firstInclusion", INT,
            new Span(3106, 3109), new Span(3111, 3114), new Span(3232, 3236),
            new Span(3432, 3435), new Span(3437, 3440), new Span(852, 863), new Span(814, 818), new Span(820, 850));
    private static final Method LAST = new Method("lastInclusion", INT,
            new Span(3162, 3165), new Span(3167, 3170), new Span(3250, 3254),
            new Span(3482, 3485), new Span(3487, 3490), new Span(906, 917), new Span(865, 869), new Span(871, 904));
    private static final Method INCLUDES = new Method("includes", "Z",
            new Span(3136, 3139), new Span(3141, 3144), new Span(3238, 3242),
            new Span(3462, 3465), new Span(3467, 3470), new Span(667, 677), new Span(635, 639), new Span(641, 665));
    private static final List<Method> METHODS = List.of(FIRST, LAST, INCLUDES);

    private final CheckedRuntimeAllocation allocation;
    private final Tree.InterfaceDefinition face;
    private final Tree.Declaration indexed;
    private final List<String> rows = new ArrayList<>();

    SearchableListRangesProduct(CheckedRuntimeAllocation allocation, Tree.InterfaceDefinition face, Tree.Declaration indexed) {
        this.allocation = allocation;
        this.face = face;
        this.indexed = indexed;
    }

    void allocate(VerifiedLanguageSourceSet.Result selection, org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedMeasure checkedMeasure,
            CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companion) throws IOException {
        var traversal = RegisteredMeasureTraversal.emit(allocation, selection, checkedMeasure);
        var measure = traversal.measure();
        var reverse = traversal.reversal();
        row("measure-factory", allocation.graph().site(measure.factory()).location(), "", RegisteredMeasureTraversal.OPEN, "nonpositive Empty");
        row("measure-forward", allocation.graph().site(measure.pull()).location(), "", RegisteredMeasureTraversal.NEXT, "first before wrapping successor");
        row("measure-reverse", allocation.graph().site(reverse.next()).location(), "", RegisteredMeasureTraversal.NEXT, "reversed indexing and checked neighbour");
        for (var method : METHODS) {
            var syntax = declaration(method);
            var formal = (Function) syntax.getDeclarationModel();
            var unit = syntax.getUnit();
            var parameters = formal.getFirstParameterList().getParameters();
            var value = parameters.size() == 2 ? parameters.getLast() : null;
            if (!formal.isDefault() || value == null || !value.isDefaulted() || !value.getType().isExactly(unit.getIntegerType())
                    || !formal.getType().isExactly(method.searches() ? unit.getOptionalType(unit.getIntegerType()) : unit.getBooleanType()))
                throw new IOException("Unexpected checked SearchableList inclusion signature: " + method.name());
            var defaultSyntax = (Tree.ValueParameterDeclaration) ((Tree.AnyMethod) syntax).getParameterLists()
                    .getFirst().getParameters().getLast();
            var defaultValue = (Tree.AttributeDeclaration) defaultSyntax.getTypedDeclaration();
            if (defaultValue.getDeclarationModel() != value.getModel()
                    || !literal(defaultValue.getSpecifierOrInitializerExpression().getExpression().getTerm(), "0"))
                throw new IOException("Unexpected inclusion default from: " + method.name());
            var entry = method.full(OWNER);
            allocation.contribution(syntax, entry, "checked-searchable-list-range");
            allocation.requireBody(source, syntax, entry);
            bind(source, syntax, method.body());
            bind(source, syntax, method.shortCall(OWNER));
            bind(source, syntax, method.supplier(OWNER));
            bind(companion, syntax, method.full(COMPANION));
            bind(companion, syntax, method.shortCall(COMPANION));
            allocation.requireSourceCall(source, entry, method.body(), source.path(), Opcode.INVOKESTATIC);
            allocation.requireSourceCall(companion, method.full(COMPANION), method.body(), source.path(), Opcode.INVOKESTATIC);
            for (var caller : List.of(method.shortCall(OWNER), method.shortCall(COMPANION))) {
                allocation.checkDerivedInvocation(caller, method.full(OWNER), Opcode.INVOKEINTERFACE);
                allocation.checkDerivedInvocation(caller, method.supplier(OWNER), Opcode.INVOKEINTERFACE);
            }
            row("body-entry", allocation.graph().site(syntax).location(), "", method.full(COMPANION), method.body().symbol());
            row("checked-default", allocation.graph().site(syntax).unit().sourceName() + ":" + defaultValue.getToken().getLine(),
                    "", method.supplier(OWNER), "from=0");
            var target = method.searches() ? indexed.getDeclarationModel() : declaration(FIRST).getDeclarationModel();
            var calls = new ArrayList<Tree.InvocationExpression>();
            var measures = new ArrayList<Tree.SegmentOp>();
            var reversals = new ArrayList<Tree.QualifiedMemberExpression>();
            syntax.visit(new Visitor() {
                @Override public void visit(Tree.InvocationExpression call) {
                    if (call.getPrimary() instanceof Tree.MemberOrTypeExpression primary && primary.getDeclaration() == target)
                        calls.add(call);
                    super.visit(call);
                }
                @Override public void visit(Tree.QualifiedMemberExpression member) {
                    if (member.getDeclaration() != null
                            && member.getDeclaration().getRefinedDeclaration() == reverse.slot().getRefinedDeclaration())
                        reversals.add(member);
                    super.visit(member);
                }
                @Override public void visit(Tree.SegmentOp operation) {
                    measures.add(operation);
                    super.visit(operation);
                }
            });
            if (calls.size() != 1 || measures.size() != (method.searches() ? 1 : 0)
                    || reversals.size() != (method == LAST ? 1 : 0))
                throw new IOException("Unexpected checked SearchableList inclusion body: " + method.name());
            if (!method.searches() && (!(((Tree.MethodDeclaration) syntax).getSpecifierExpression().getExpression()
                    .getTerm() instanceof Tree.Exists exists) || exists.getTerm() != calls.getFirst()))
                throw new IOException("Unexpected checked SearchableList includes existence");
            var dynamic = method.searches() ? INDEXED : FIRST.full(OWNER);
            allocation.contributionCall(syntax, calls.getFirst(), target, method.body(), dynamic, Opcode.INVOKEINTERFACE);
            if (method.searches()) {
                var range = measures.getFirst();
                var size = unit.getListDeclaration().getMember("size", null, false);
                var sublist = parameters.getFirst().getModel();
                verifyLoop((Tree.MethodDefinition) syntax, range, method == LAST ? reversals.getFirst() : null,
                        calls.getFirst(), sublist);
                if (!(range.getRightTerm() instanceof Tree.DifferenceOp length)
                        || !(length.getRightTerm() instanceof Tree.QualifiedMemberExpression sublistSize)
                        || !reads(sublistSize.getPrimary(), sublist)
                        || sublistSize.getDeclaration().getRefinedDeclaration() != size.getRefinedDeclaration()
                        || !(length.getLeftTerm() instanceof Tree.SumOp add) || !literal(add.getRightTerm(), "1")
                        || !(add.getLeftTerm() instanceof Tree.DifferenceOp offset) || !reads(offset.getRightTerm(), value.getModel())
                        || !(offset.getLeftTerm() instanceof Tree.BaseMemberExpression receiverSize)
                        || receiverSize.getDeclaration().getRefinedDeclaration() != size.getRefinedDeclaration()
                        || (method == FIRST ? !reads(range.getLeftTerm(), value.getModel()) : !literal(range.getLeftTerm(), "0")))
                    throw new IOException("Unexpected checked inclusion measure operands: " + method.name());
                for (var read : List.of(receiverSize, sublistSize))
                    allocation.contributionCall(syntax, read, read.getDeclaration(), method.body(), SIZE, Opcode.INVOKEINTERFACE);
                if (method == LAST) {
                    var read = reversals.getFirst();
                    allocation.contributionCall(syntax, read, read.getDeclaration(), method.body(),
                            RegisteredMeasureTraversal.OPEN, Opcode.INVOKESTATIC);
                }
                allocation.contributionCall(syntax, range, measure.factory().getDeclarationModel(),
                        method.body(), RegisteredMeasureTraversal.OPEN, Opcode.INVOKESTATIC);
                allocation.requireSourceCall(source, method.body(), RegisteredMeasureTraversal.OPEN,
                        traversal.source().path(), Opcode.INVOKESTATIC);
                allocation.requireSourceCall(source, method.body(), RegisteredMeasureTraversal.HAS_NEXT,
                        traversal.source().path(), Opcode.INVOKEVIRTUAL);
                allocation.requireSourceCall(source, method.body(), RegisteredMeasureTraversal.NEXT,
                        traversal.source().path(), Opcode.INVOKEVIRTUAL);
                allocation.checkDerivedInvocation(method.body(), SIZE, Opcode.INVOKEINTERFACE);
                allocation.checkDerivedInvocation(method.body(), BOX, Opcode.INVOKESTATIC);
            }
        }
    }

    private static void verifyLoop(Tree.MethodDefinition body, Tree.SegmentOp measure, Tree.QualifiedMemberExpression reversed,
            Tree.InvocationExpression call, Declaration sublist) throws IOException {
        var loop = (Tree.ForStatement) body.getBlock().getStatements().getFirst();
        var iterator = (Tree.ValueIterator) loop.getForClause().getForIterator();
        var iteration = iterator.getSpecifierExpression().getExpression().getTerm();
        var branch = (Tree.IfStatement) loop.getForClause().getBlock().getStatements().getFirst();
        var condition = (Tree.BooleanCondition) branch.getIfClause().getConditionList().getConditions().getFirst();
        var result = (Tree.Return) branch.getIfClause().getBlock().getStatements().getFirst();
        var exhausted = (Tree.Return) loop.getElseClause().getBlock().getStatements().getFirst();
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        if ((reversed == null ? iteration != measure : iteration != reversed)
                || condition.getExpression().getTerm() != call || arguments.size() != 2
                || !reads(((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm(), iterator.getVariable().getDeclarationModel())
                || !reads(((Tree.ListedArgument) arguments.getLast()).getExpression().getTerm(), sublist)
                || !reads(result.getExpression().getTerm(), iterator.getVariable().getDeclarationModel())
                || !exhausted.getExpression().getTypeModel().isSubtypeOf(body.getUnit().getNullType()))
            throw new IOException("Unexpected checked SearchableList loop and else exits: " + body.getDeclarationModel());
    }

    private static boolean literal(Tree.Term syntax, String value) {
        return syntax instanceof Tree.NaturalLiteral number && number.getText().equals(value);
    }

    private static boolean reads(Tree.Term syntax, Declaration origin) {
        return syntax instanceof Tree.BaseMemberExpression read && read.getDeclaration() == origin;
    }

    private void bind(CheckedRuntimeAllocation.SourceUnit unit, Tree.Declaration syntax, Slot slot) {
        allocation.contribution(syntax, slot, "derived-searchable-list-range");
        allocation.requireDerived(syntax, slot);
        allocation.requireSlot(unit, slot);
    }

    private Tree.Declaration declaration(Method method) {
        var model = face.getDeclarationModel().getDirectMember(method.name(), null, false);
        return face.getInterfaceBody().getStatements().stream().filter(Tree.Declaration.class::isInstance)
                .map(Tree.Declaration.class::cast).filter(member -> member.getDeclarationModel() == model).findFirst().orElseThrow();
    }

    String face(String java) {
        var methods = new StringBuilder();
        for (var method : METHODS) {
            methods.append("""
                        default %1$s %2$s(List<? extends Element> sublist, long from) {
                            return $%2$s$body$(this, sublist, from);
                        }

                        default long %2$s$from(List<? extends Element> sublist) { return 0L; }

                        default %1$s %2$s(List<? extends Element> sublist) {
                            return %2$s(sublist, %2$s$from(sublist));
                        }

                        static <Element> %1$s $%2$s$body$(SearchableList<Element> receiver,
                                List<? extends Element> sublist, long from) {
                    """.formatted(method.jvmType(), method.name()));
            if (method.searches()) {
                methods.append("""
                                List<Element> list = receiver;
                                long length = list.getSize() - from + 1L - sublist.getSize();
                                var cursor = IntegerMeasureCursor$.open(%s, length, %s);
                                while (cursor.hasNext()) {
                                    long index = cursor.next();
                                    if (receiver.includesAt(index, sublist)) return Integer.instance(index);
                                }
                                return null;
                        }

                    """.formatted(method == LAST ? "0L" : "from", method == LAST));
            } else {
                methods.append("""
                                return receiver.firstInclusion(sublist, from) != null;
                        }

                    """);
            }
        }
        return append(java, methods.toString());
    }

    String companion(String java) {
        var methods = new StringBuilder();
        for (var method : METHODS)
            methods.append("""
                        public %1$s %2$s(List<? extends Element> sublist, long from) {
                            return SearchableList.$%2$s$body$($this, sublist, from);
                        }

                        public %1$s %2$s(List<? extends Element> sublist) {
                            return $this.%2$s(sublist, $this.%2$s$from(sublist));
                        }

                    """.formatted(method.jvmType(), method.name()));
        return append(java, methods.toString());
    }

    private static String append(String previous, String members) {
        return previous.substring(0, previous.lastIndexOf('}')) + "\n" + members + "}\n";
    }

    void nativeOwners(Map<String, String> generated, NativeSourceInventory inventory, byte[] array, byte[] string) throws IOException {
        emitNative(generated, inventory, FloatArrayRuntimeProduct.OWNER, array);
        emitNative(generated, inventory, LanguageRuntime.STRING, string);
    }

    private void emitNative(Map<String, String> generated, NativeSourceInventory inventory, String owner, byte[] bytes) throws IOException {
        var path = owner.replace('.', '/') + ".java";
        var input = inventory.requireEntry("language/runtime/" + path);
        var raw = new String(bytes, StandardCharsets.UTF_8).lines().toList();
        var declaration = (TypeDeclaration) allocation.graph().unit("language/src/" + path.replace(".java", ".ceylon"))
                .unit().compilationUnit().getDeclarations().getFirst().getDeclarationModel();
        var members = new StringBuilder();
        var accessor = new Slot(owner, ACCESSOR, ACCESS);
        boolean text = owner.equals(LanguageRuntime.STRING);
        for (var method : METHODS) {
            var model = declaration(method);
            var shortCall = method.shortCall(owner);
            var full = method.full(owner);
            nativeSpan(members, input, raw, bytes, declaration, model, shortCall, text ? method.stringShort() : method.arrayShort());
            nativeSpan(members, input, raw, bytes, declaration, model, method.supplier(owner), text ? method.stringDefault() : method.arrayDefault());
            nativeSpan(members, input, raw, bytes, declaration, model, full, text ? method.stringBoxed() : method.arrayFull());
            allocation.checkDerivedInvocation(full, accessor, Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(full, method.full(COMPANION), Opcode.INVOKEVIRTUAL);
            if (!text) {
                allocation.checkDerivedInvocation(shortCall, accessor, Opcode.INVOKEVIRTUAL);
                allocation.checkDerivedInvocation(shortCall, method.shortCall(COMPANION), Opcode.INVOKEVIRTUAL);
                continue;
            }
            var staticShort = method.staticShort();
            var staticFull = method.staticFull();
            nativeSpan(members, input, raw, bytes, declaration, model, staticShort, method.stringStaticShort());
            nativeSpan(members, input, raw, bytes, declaration, model, staticFull, method.stringStaticFull());
            allocation.checkDerivedInvocation(shortCall, staticShort, Opcode.INVOKESTATIC);
            allocation.checkDerivedInvocation(staticShort, staticFull, Opcode.INVOKESTATIC);
            allocation.checkDerivedInvocation(full, staticFull, Opcode.INVOKESTATIC);
            allocation.checkDerivedInvocation(staticFull, full, Opcode.INVOKEVIRTUAL);
            var platform = "java.lang.String";
            allocation.checkDerivedInvocation(staticFull, new Slot(platform, "offsetByCodePoints", "(II)I"), Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(staticFull, new Slot(platform,
                    method == LAST ? "lastIndexOf" : "indexOf", "(" + TEXT + "I)I"), Opcode.INVOKEVIRTUAL);
            if (method.searches()) {
                allocation.checkDerivedInvocation(staticFull, new Slot(platform, "codePointCount", "(II)I"), Opcode.INVOKEVIRTUAL);
                allocation.checkDerivedInvocation(staticFull, BOX, Opcode.INVOKESTATIC);
            }
            if (method == LAST) allocation.checkDerivedInvocation(staticFull,
                    new Slot("org.eclipse.ceylon.compiler.java.Util", "toInt", "(J)I"), Opcode.INVOKESTATIC);
        }
        generated.compute(path, (ignored, previous) -> append(previous, members.toString()));
    }

    private void nativeSpan(StringBuilder members, NativeSourceInventory.Entry input, List<String> raw, byte[] bytes,
            TypeDeclaration receiver, Tree.Declaration syntax, Slot slot, Span span) throws IOException {
        var selected = String.join("\n", raw.subList(span.first() - 1, span.last()));
        if (!selected.contains(slot.member() + "(") || !selected.stripTrailing().endsWith("}"))
            throw new IOException("Unexpected pinned native inclusion span: " + input.source() + ":" + span.first());
        allocation.contribution(syntax, slot, "derived-searchable-list-range-native");
        allocation.requireNativeForwarder(syntax, receiver, slot, input, bytes, span.first(), span.last());
        // Qualify the added annotation in the selected suffix to preserve line numbers of prior String bodies.
        if (selected.contains("@Defaulted ")) selected = AppliedInterfaceGraph.replace(selected, "@Defaulted ",
                "@org.eclipse.ceylon.compiler.java.metadata.Defaulted ");
        members.append(selected).append("\n\n");
        row(slot.member().endsWith("$from") ? "native-default" : "native-span", input.source(), input.sha256(), slot,
                span.first() + "-" + span.last());
    }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        for (var method : METHODS) {
            var result = method.searches() ? "ARETURN" : "IRETURN";
            for (var receiver : List.of(OWNER, COMPANION))
                CompanionDispatchProof.verifyBound(classes, models, method.full(receiver), method.name(),
                        Set.of(method.descriptor()), method.body(), 0, RECEIVER);
            var target = method.searches() ? INDEXED : FIRST.full(OWNER);
            CompanionDispatchProof.verifyReceiverOperands(classes, models, method.body(), target, Opcode.INVOKEINTERFACE, 0, 1);
            var condition = List.of("load 1", "INSTANCEOF ceylon/language/String", "IFEQ");
            var companion = "ceylon/language/SearchableList$impl.";
            var text = "ceylon/language/String.";
            CompanionDispatchProof.verifyBranchTail(classes, models, method.full(LanguageRuntime.STRING), condition,
                    List.of("load 0", "INVOKEVIRTUAL " + text + ACCESSOR + ACCESS,
                            "load 1", "load 2", "INVOKEVIRTUAL " + companion + method.name() + method.descriptor(), result));
            CompanionDispatchProof.verifyBranchTail(classes, models, method.staticFull(), condition,
                    List.of("load 0", "INVOKESTATIC " + text + "instance(" + TEXT + ")Lceylon/language/String;",
                            "load 1", "load 2", "INVOKEVIRTUAL " + text + method.name() + method.descriptor(), result));
            var array = "ceylon/language/Array.";
            for (boolean omitted : List.of(false, true)) {
                var descriptor = omitted ? method.shortDescriptor() : method.descriptor();
                var slot = omitted ? method.shortCall(FloatArrayRuntimeProduct.OWNER) : method.full(FloatArrayRuntimeProduct.OWNER);
                var route = new ArrayList<>(List.of("load 0", "INVOKEVIRTUAL " + array + ACCESSOR + ACCESS, "load 1"));
                if (!omitted) route.add("load 2");
                route.add("INVOKEVIRTUAL " + companion + method.name() + descriptor);
                route.add(result);
                verifyRoute(classes, models, slot, route);
            }
        }
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tsha256\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows), StandardCharsets.UTF_8);
    }

    private void row(String kind, String source, String digest, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, source, digest, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }
}
