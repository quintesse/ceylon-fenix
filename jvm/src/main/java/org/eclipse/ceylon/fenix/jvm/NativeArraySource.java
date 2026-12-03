package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.DefaultCaseLabelTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParameterizedTypeTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.StatementTree;
import com.sun.source.tree.SwitchTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.TypeCastTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import com.sun.source.tree.MethodTree;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.List;
import javax.lang.model.element.Modifier;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Location;

/** Retains source bodies that run over the backend's checked object-array storage. */
final class NativeArraySource {
    private static final String ARRAY = "ceylon/language/Array.java";
    private static final String ORIGIN = "language/runtime/" + ARRAY;
    private static final String DIGEST = "bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da";
    static final String UTILITY_OWNER = "org.eclipse.ceylon.compiler.java.Util";
    private static final String UTILITY_SOURCE = "org/eclipse/ceylon/compiler/java/Util.java";
    static final String UTILITY_ORIGIN = "language/runtime/" + UTILITY_SOURCE;
    private static final String UTILITY_DIGEST = "6c2ca25d55872a9026894ddcb57476f877210edf5fc00d69fc435fb8cd70b502";

    static Path stageUtility(Path directory) throws IOException {
        var file = directory.resolve(UTILITY_SOURCE);
        Files.createDirectories(file.getParent());
        return Files.write(file, readPinned(UTILITY_SOURCE, UTILITY_DIGEST));
    }


    record Parameter(String type, String name) {}
    record Call(String name, int arity) {}
    record Body(List<Parameter> parameters, String body, Location location, List<Binding> bindings,
                List<Call> calls, List<PhysicalBranch> branches) {
        String parameter() { return parameters.getFirst().name(); }

        String rebound(String owner) {
            return rebound(owner, Map.of("Array", owner));
        }

        String rebound(String owner, Map<String, String> symbols) {
            var source = new StringBuilder(body);
            var unallocated = new ArrayList<Range>();
            for (var branch : branches) if (symbols.containsKey(branch.nonnullField())) {
                unallocated.add(branch.condition());
                unallocated.add(branch.alternative());
            }
            for (var range : unallocated)
                for (int i = range.start(); i < range.end(); i++) {
                    var c = source.charAt(i);
                    if (c != '\r' && c != '\n') source.setCharAt(i, ' ');
                }
            for (var binding : bindings.reversed()) {
                if (unallocated.stream().anyMatch(range -> range.contains(binding.start()))) continue;
                var replacement = binding.symbol() == null ? binding.target()
                        : binding.symbol().equals("Array") ? owner : symbols.getOrDefault(binding.symbol(), binding.target());
                if (replacement != null) source.replace(binding.start(), binding.end(), replacement);
            }
            return source.toString();
        }
    }

    private record Binding(int start, int end, String target, String symbol) {}
    private record Range(int start, int end) {
        boolean contains(int offset) { return offset >= start && offset < end; }
    }
    private record PhysicalBranch(String nonnullField, Range condition, Range alternative) {}
    private record Dependencies(List<Binding> bindings, List<Call> calls, List<PhysicalBranch> branches) {}

    private record Member(String name, String result, Body body, boolean publicMember) {}
    private record Source(List<Member> members, Body listCopy, Body arrayCopy) {}

    static Body listCopy() {
        if (Bodies.source.listCopy() == null)
            throw new IllegalStateException("Pinned Array source has no object-array List copy body");
        return Bodies.source.listCopy();
    }

    static Body arrayCopy() {
        if (Bodies.source.arrayCopy() == null)
            throw new IllegalStateException("Pinned Array source has no object-array copy body");
        return Bodies.source.arrayCopy();
    }

    static Body elementRead(String javaGetter) {
        var matches = Bodies.members.stream().filter(member -> member.publicMember() && member.name().equals(javaGetter)
                && member.result().equals("Element") && member.body().parameters().isEmpty()).toList();
        if (matches.size() != 1) throw new IllegalStateException("No unique authenticated Array element read: " + javaGetter);
        return matches.getFirst().body();
    }

    static Body predicate(String checkedName) {
        var matches = Bodies.members.stream().filter(member -> member.publicMember() && member.name().equals(checkedName)
                && member.result().equals("Element") && member.body().parameters().size() == 1
                && member.body().parameters().getFirst().type().equals("Callable<? extends Boolean>")).toList();
        if (matches.size() != 1) throw new IllegalStateException("No unique authenticated Array predicate: " + checkedName);
        return matches.getFirst().body();
    }

    static Body slice(String checkedName, int arity) {
        var matches = Bodies.members.stream().filter(member -> member.publicMember() && member.name().equals(checkedName)
                && member.result().equals("Array<Element>") && member.body().parameters().size() == arity
                && member.body().parameters().stream().allMatch(parameter ->
                    parameter.type().equals("Integer") || parameter.type().equals("long"))).toList();
        if (matches.size() != 1) throw new IllegalStateException("No unique authenticated Array slice: " + checkedName);
        return matches.getFirst().body();
    }

    static Body ordering(String name, boolean mutation) {
        var result = mutation ? "void" : "Sequential<? extends Element>";
        var matches = Bodies.members.stream().filter(member -> member.publicMember() && member.name().equals(name)
                && member.result().equals(result) && member.body().parameters().size() == 1
                && member.body().parameters().getFirst().type().equals("Callable<? extends Comparison>")).toList();
        if (matches.size() != 1) throw new IllegalStateException("No unique authenticated Array ordering body: " + name);
        return matches.getFirst().body();
    }

    static Body helper(String name, String result) {
        return findHelper(name, result).orElseThrow(() -> new IllegalStateException("No unique authenticated Array helper: " + name));
    }

    static java.util.Optional<Body> findHelper(String name, String result) {
        var matches = Bodies.members.stream().filter(member -> member.name().equals(name)
                && member.result().equals(result) && member.body().parameters().isEmpty()).toList();
        if (matches.size() > 1) throw new IllegalStateException("Ambiguous authenticated Array helper: " + name);
        return matches.stream().findFirst().map(Member::body);
    }

    static Body storageWriter(String name) {
        var methods = Bodies.members.stream().filter(member -> member.name().equals(name)
                && member.result().equals("java.lang.Object")
                && member.body().parameters().stream().map(Parameter::type).toList().equals(List.of("long", "Element"))).toList();
        if (methods.size() != 1) throw new IllegalStateException("No unique authenticated Array storage writer: " + name);
        return methods.getFirst().body();
    }

    private static final class Bodies {
        private static final Source source = read();
        private static final List<Member> members = source.members();
    }

    private static Dependencies dependencies(MethodTree method, ClassTree owner, CompilationUnitTree unit,
            SourcePositions positions, Map<String, String> staticImports, Map<String, String> types, long bodyStart) {
        var bindings = new ArrayList<Binding>();
        var calls = new ArrayList<Call>();
        var branches = new ArrayList<PhysicalBranch>();
        method.getBody().accept(new TreeScanner<Void, Void>() {
            @Override public Void visitNewClass(NewClassTree construction, Void context) {
                var type = construction.getIdentifier();
                var raw = type instanceof ParameterizedTypeTree applied ? applied.getType() : type;
                if (raw instanceof IdentifierTree name) {
                    var nominal = name.getName().toString();
                    if (name.getName().contentEquals(owner.getSimpleName())) {
                        bind(type, null, nominal);
                    } else if (nominal.equals("ArraySequence") && construction.getArguments().size() == 2
                            && construction.getArguments().getFirst() instanceof IdentifierTree descriptor
                            && descriptor.getName().contentEquals("$reifiedElement")) {
                        bind(type, null, nominal);
                        eraseMetadata(descriptor, construction.getArguments().getLast(), nominal);
                    }
                }
                return super.visitNewClass(construction, context);
            }

            @Override public Void visitMethodInvocation(MethodInvocationTree call, Void context) {
                if (call.getMethodSelect() instanceof IdentifierTree name) {
                    var local = name.getName().toString();
                    var path = staticImports.get(local);
                    if (path != null) bind(name, path, null);
                    else {
                        calls.add(new Call(local, call.getArguments().size()));
                        bind(name, null, local);
                    }
                } else if (call.getMethodSelect() instanceof MemberSelectTree member
                        && member.getExpression() instanceof IdentifierTree qualifier) {
                    if (qualifier.getName().contentEquals("Integer") && member.getIdentifier().contentEquals("instance")
                            && call.getArguments().size() == 1) {
                        // The checked private Integer argument carrier is a JVM long.
                        bind(member, "java.lang.Long.valueOf", null);
                    } else if (member.getIdentifier().contentEquals("$call$")
                            && method.getParameters().stream().anyMatch(parameter ->
                                parameter.getName().contentEquals(qualifier.getName())
                                    && parameter.getType() instanceof ParameterizedTypeTree callable
                                    && callable.getType() instanceof IdentifierTree ownerType
                                    && ownerType.getName().contentEquals("Callable"))) {
                        bindMember(member);
                    } else if (member.getIdentifier().contentEquals("getArrayElementClass")
                            && call.getArguments().isEmpty()
                            && method.getParameters().stream().anyMatch(parameter ->
                                parameter.getName().contentEquals(qualifier.getName())
                                    && parameter.getType() instanceof IdentifierTree ownerType
                                    && ownerType.getName().contentEquals("TypeDescriptor"))) {
                        bind(call, null, "$elementClass");
                        return null;
                    } else if (member.getIdentifier().contentEquals("get_") && call.getArguments().isEmpty()) {
                        bind(call, null, qualifier.getName().toString());
                        return null;
                    } else {
                        bindMember(member);
                    }
                } else if (call.getMethodSelect() instanceof MemberSelectTree member
                        && member.getExpression() instanceof MemberSelectTree receiver
                        && receiver.getIdentifier().contentEquals("this")
                        && receiver.getExpression() instanceof IdentifierTree name
                        && name.getName().contentEquals(owner.getSimpleName())) {
                    calls.add(new Call(member.getIdentifier().toString(), call.getArguments().size()));
                }
                return super.visitMethodInvocation(call, context);
            }

            @Override public Void visitIf(IfTree branch, Void context) {
                var condition = branch.getCondition();
                while (condition instanceof ParenthesizedTree group) condition = group.getExpression();
                if (condition instanceof BinaryTree comparison && comparison.getKind() == Tree.Kind.NOT_EQUAL_TO
                        && comparison.getLeftOperand() instanceof IdentifierTree name
                        && comparison.getRightOperand().getKind() == Tree.Kind.NULL_LITERAL
                        && branch.getElseStatement() != null) {
                    var then = branch.getThenStatement();
                    branches.add(new PhysicalBranch(name.getName().toString(), new Range(start(branch), start(then)),
                            new Range(end(then), end(branch))));
                }
                return super.visitIf(branch, context);
            }

            @Override public Void visitVariable(VariableTree local, Void context) {
                if (local.getType() instanceof ParameterizedTypeTree applied
                        && applied.getType() instanceof IdentifierTree name && name.getName().contentEquals(owner.getSimpleName()))
                    bind(applied, null, owner.getSimpleName().toString());
                if (local.getType() instanceof ParameterizedTypeTree applied
                        && applied.getType() instanceof IdentifierTree name && name.getName().contentEquals("Iterator")) {
                    bind(applied, null, name.getName().toString());
                }
                return super.visitVariable(local, context);
            }

            @Override public Void visitTypeCast(TypeCastTree cast, Void context) {
                if (cast.getType() instanceof ParameterizedTypeTree applied
                        && applied.getType() instanceof IdentifierTree name && name.getName().contentEquals("Sequential"))
                    bind(applied, null, name.getName().toString());
                return super.visitTypeCast(cast, context);
            }

            @Override public Void visitMemberSelect(MemberSelectTree member, Void context) {
                if (member.getIdentifier().contentEquals("this") && member.getExpression() instanceof IdentifierTree name
                        && name.getName().contentEquals(owner.getSimpleName()))
                    bind(name, null, owner.getSimpleName().toString());
                return super.visitMemberSelect(member, context);
            }

            @Override public Void visitIdentifier(IdentifierTree name, Void context) {
                var spelling = name.getName().toString();
                if (types.containsKey(spelling)) bind(name, types.get(spelling), null);
                else if (spelling.equals("Comparison") || spelling.equals("objectArray") || spelling.equals("AssertionError")
                        || spelling.equals("Util"))
                    bind(name, null, spelling);
                return super.visitIdentifier(name, context);
            }

            private void eraseMetadata(Tree argument, Tree next, String owner) {
                bindings.add(new Binding(start(argument), start(next), null, owner + " metadata"));
            }

            private void bindMember(MemberSelectTree member) {
                var identifier = member.getIdentifier().toString();
                int selectorEnd = end(member);
                bindings.add(new Binding(selectorEnd - identifier.length(), selectorEnd, null, identifier));
            }

            private void bind(Tree tree, String target, String symbol) {
                var end = Math.toIntExact(positions.getEndPosition(unit, tree) - bodyStart);
                bindings.add(new Binding(start(tree), end, target, symbol));
            }

            private int start(Tree tree) {
                return Math.toIntExact(positions.getStartPosition(unit, tree) - bodyStart);
            }

            private int end(Tree tree) {
                return Math.toIntExact(positions.getEndPosition(unit, tree) - bodyStart);
            }
        }, null);
        return new Dependencies(bindings.stream().sorted(Comparator.comparingInt(Binding::start)).toList(),
                List.copyOf(calls), List.copyOf(branches));
    }

    private static boolean storageCopy(MethodTree method, String input) {
        return method.getModifiers().getFlags().contains(Modifier.STATIC)
                && method.getReturnType().toString().equals("java.lang.Object")
                && method.getParameters().stream().map(parameter -> parameter.getType().toString()).toList()
                    .equals(List.of("TypeDescriptor", input + "<? extends Element>"));
    }

    private static Body objectStorageCopy(MethodTree method, ClassTree owner, CompilationUnitTree unit,
            SourcePositions positions, Map<String, String> imports, Map<String, String> types, String text) {
        var declarations = method.getBody().getStatements();
        var kept = new ArrayList<StatementTree>();
        for (var statement : declarations) {
            if (statement instanceof VariableTree)
                kept.add(statement);
            if (statement instanceof SwitchTree alternatives)
                for (var arm : alternatives.getCases())
                    if (arm.getLabels().stream().anyMatch(DefaultCaseLabelTree.class::isInstance))
                        kept.addAll(arm.getStatements());
        }
        if (kept.size() < 3)
            throw new IllegalStateException("Pinned Array copy has no object storage branch");

        long start = positions.getStartPosition(unit, method.getBody());
        long end = positions.getEndPosition(unit, method.getBody());
        var at = new Location(ORIGIN, Math.toIntExact(unit.getLineMap().getLineNumber(start)),
                Math.toIntExact(unit.getLineMap().getColumnNumber(start)));
        var original = text.substring(Math.toIntExact(start), Math.toIntExact(end));
        var projected = new StringBuilder(original.replaceAll("[^\r\n]", " "));
        projected.setCharAt(0, original.charAt(0));
        projected.setCharAt(projected.length() - 1, original.charAt(original.length() - 1));
        var retained = new ArrayList<Range>();
        for (var statement : kept) {
            var first = Math.toIntExact(positions.getStartPosition(unit, statement) - start);
            var last = Math.toIntExact(positions.getEndPosition(unit, statement) - start);
            projected.replace(first, last, original.substring(first, last));
            retained.add(new Range(first, last));
        }
        var deps = dependencies(method, owner, unit, positions, imports, types, start);
        var bindings = deps.bindings().stream().filter(binding -> retained.stream().anyMatch(range ->
                range.contains(binding.start()) && range.contains(binding.end() - 1))).toList();
        var source = method.getParameters().getLast();
        var parameters = List.of(new Parameter(source.getType().toString(), source.getName().toString()));
        return new Body(parameters, projected.toString(), at, bindings, List.of(), List.of());
    }

    private static Source read() {
        try {
            var bytes = readPinned(ARRAY, DIGEST);
            var file = Files.createTempFile("fenix-native-array-", ".java");
            try {
                Files.write(file, bytes);
                var text = new String(bytes, StandardCharsets.UTF_8);
                return IsolatedJavac.parse(List.of(file), (unit, positions) -> {
                    var members = new ArrayList<Member>();
                    var owner = unit.getTypeDecls().stream().filter(ClassTree.class::isInstance)
                            .map(ClassTree.class::cast).filter(type -> type.getSimpleName().contentEquals("Array"))
                            .findFirst().orElseThrow();
                    if (!unit.getPackageName().toString().equals("ceylon.language"))
                        throw new IllegalStateException("Pinned Array source has an unexpected package");
                    var imports = bindingImports(unit, true);
                    var types = bindingImports(unit, false);
                    Body listCopy = null;
                    Body arrayCopy = null;
                    for (var item : owner.getMembers()) {
                        if (!(item instanceof MethodTree method)
                                || method.getReturnType() == null || method.getBody() == null) continue;
                        if (method.getModifiers().getFlags().contains(Modifier.STATIC)) {
                            if (storageCopy(method, "List")) {
                                if (listCopy != null) throw new IllegalStateException("Ambiguous native copy from List");
                                listCopy = objectStorageCopy(method, owner, unit, positions, imports, types, text);
                            } else if (storageCopy(method, owner.getSimpleName().toString())) {
                                if (arrayCopy != null) throw new IllegalStateException("Ambiguous native copy from Array");
                                arrayCopy = objectStorageCopy(method, owner, unit, positions, imports, types, text);
                            }
                            continue;
                        }
                        long begin = positions.getStartPosition(unit, method.getBody());
                        long end = positions.getEndPosition(unit, method.getBody());
                        var at = new Location(ORIGIN, Math.toIntExact(unit.getLineMap().getLineNumber(begin)),
                                Math.toIntExact(unit.getLineMap().getColumnNumber(begin)));
                        var parameters = method.getParameters().stream().map(parameter ->
                                new Parameter(parameter.getType().toString(), parameter.getName().toString())).toList();
                        var dependencies = dependencies(method, owner, unit, positions, imports, types, begin);
                        members.add(new Member(method.getName().toString(), method.getReturnType().toString(),
                                new Body(parameters, text.substring(Math.toIntExact(begin), Math.toIntExact(end)), at,
                                        dependencies.bindings(), dependencies.calls(), dependencies.branches()),
                                method.getModifiers().getFlags().contains(Modifier.PUBLIC)));
                    }
                    return new Source(List.copyOf(members), listCopy, arrayCopy);
                }).getFirst();
            } finally {
                Files.delete(file);
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
    private static Map<String, String> bindingImports(CompilationUnitTree unit, boolean statics) {
        return unit.getImports().stream().filter(entry -> entry.isStatic() == statics)
                .map(entry -> entry.getQualifiedIdentifier().toString()).filter(name -> !name.endsWith(".*"))
                .filter(name -> statics || name.startsWith("java."))
                .collect(Collectors.toMap(name -> name.substring(name.lastIndexOf('.') + 1), name -> name));
    }

    private static byte[] readPinned(String resource, String digest) throws IOException {
        try (var source = NativeArraySource.class.getResourceAsStream("library/" + resource)) {
            if (source == null) throw new IOException("Missing native source: " + resource);
            var bytes = source.readAllBytes();
            if (!digest.equals(NativeNumbers.digest(bytes))) throw new IOException("Pinned source mismatch: " + resource);
            return bytes;
        }
    }

}
