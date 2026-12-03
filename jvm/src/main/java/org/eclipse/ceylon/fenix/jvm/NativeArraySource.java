package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParameterizedTypeTree;
import com.sun.source.tree.Tree;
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
                List<Call> calls) {
        String parameter() { return parameters.getFirst().name(); }

        String rebound(String owner) {
            var source = new StringBuilder(body);
            for (var binding : bindings.reversed())
                source.replace(binding.start(), binding.end(), binding.target() == null ? owner : binding.target());
            return source.toString();
        }
    }

    private record Binding(int start, int end, String target) {}
    private record Dependencies(List<Binding> bindings, List<Call> calls) {}

    private record Member(String name, String result, Body body) {}

    static Body predicate(String checkedName) {
        var matches = Bodies.members.stream().filter(member -> member.name().equals(checkedName)
                && member.result().equals("Element") && member.body().parameters().size() == 1
                && member.body().parameters().getFirst().type().equals("Callable<? extends Boolean>")).toList();
        if (matches.size() != 1) throw new IllegalStateException("No unique authenticated Array predicate: " + checkedName);
        return matches.getFirst().body();
    }

    static Body slice(String checkedName, int arity) {
        var matches = Bodies.members.stream().filter(member -> member.name().equals(checkedName)
                && member.result().equals("Array<Element>") && member.body().parameters().size() == arity
                && member.body().parameters().stream().allMatch(parameter ->
                    parameter.type().equals("Integer") || parameter.type().equals("long"))).toList();
        if (matches.size() != 1) throw new IllegalStateException("No unique authenticated Array slice: " + checkedName);
        return matches.getFirst().body();
    }

    private static final class Bodies {
        private static final List<Member> members = read();
    }

    private static Dependencies dependencies(MethodTree method, ClassTree owner, CompilationUnitTree unit,
            SourcePositions positions, Map<String, String> imports, long bodyStart) {
        var bindings = new ArrayList<Binding>();
        var calls = new ArrayList<Call>();
        method.getBody().accept(new TreeScanner<Void, Void>() {
            @Override public Void visitNewClass(NewClassTree construction, Void context) {
                var type = construction.getIdentifier();
                var raw = type instanceof ParameterizedTypeTree applied ? applied.getType() : type;
                if (raw instanceof IdentifierTree name && name.getName().contentEquals(owner.getSimpleName()))
                    bind(type, null);
                return super.visitNewClass(construction, context);
            }

            @Override public Void visitMethodInvocation(MethodInvocationTree call, Void context) {
                if (call.getMethodSelect() instanceof IdentifierTree name) {
                    var path = imports.get(name.getName().toString());
                    if (path != null) bind(name, path);
                    else calls.add(new Call(name.getName().toString(), call.getArguments().size()));
                } else if (call.getMethodSelect() instanceof MemberSelectTree member
                        && member.getExpression() instanceof IdentifierTree qualifier
                        && qualifier.getName().contentEquals("Integer") && member.getIdentifier().contentEquals("instance")
                        && call.getArguments().size() == 1) {
                    // The checked private Integer argument carrier is a JVM long.
                    bind(member, "java.lang.Long.valueOf");
                }
                return super.visitMethodInvocation(call, context);
            }

            private void bind(Tree tree, String target) {
                var begin = Math.toIntExact(positions.getStartPosition(unit, tree) - bodyStart);
                var end = Math.toIntExact(positions.getEndPosition(unit, tree) - bodyStart);
                bindings.add(new Binding(begin, end, target));
            }
        }, null);
        return new Dependencies(bindings.stream().sorted(Comparator.comparingInt(Binding::start)).toList(),
                List.copyOf(calls));
    }

    private static List<Member> read() {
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
                    var imports = unit.getImports().stream().filter(entry -> entry.isStatic())
                            .map(entry -> entry.getQualifiedIdentifier().toString())
                            .filter(name -> !name.endsWith(".*"))
                            .collect(Collectors.toMap(name -> name.substring(name.lastIndexOf('.') + 1), name -> name));
                    for (var item : owner.getMembers()) {
                        if (!(item instanceof MethodTree method)
                                || !method.getModifiers().getFlags().contains(Modifier.PUBLIC)
                                || method.getModifiers().getFlags().contains(Modifier.STATIC)
                                || method.getReturnType() == null || method.getBody() == null) continue;
                        long begin = positions.getStartPosition(unit, method.getBody());
                        long end = positions.getEndPosition(unit, method.getBody());
                        var at = new Location(ORIGIN, Math.toIntExact(unit.getLineMap().getLineNumber(begin)),
                                Math.toIntExact(unit.getLineMap().getColumnNumber(begin)));
                        var parameters = method.getParameters().stream().map(parameter ->
                                new Parameter(parameter.getType().toString(), parameter.getName().toString())).toList();
                        var dependencies = dependencies(method, owner, unit, positions, imports, begin);
                        members.add(new Member(method.getName().toString(), method.getReturnType().toString(),
                                new Body(parameters, text.substring(Math.toIntExact(begin), Math.toIntExact(end)), at,
                                        dependencies.bindings(), dependencies.calls())));
                    }
                    return List.copyOf(members);
                }).getFirst();
            } finally {
                Files.delete(file);
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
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
