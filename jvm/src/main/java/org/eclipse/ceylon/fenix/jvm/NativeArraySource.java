package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.MethodTree;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import javax.lang.model.element.Modifier;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Location;

/** Retains source bodies that run over the backend's checked object-array storage. */
final class NativeArraySource {
    private static final String ARRAY = "ceylon/language/Array.java";
    private static final String ORIGIN = "language/runtime/" + ARRAY;
    private static final String DIGEST = "bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da";

    record Body(String parameter, String body, Location location) {}

    private record Member(String name, Body body) {}

    static Body predicate(String checkedName) {
        var matches = Bodies.members.stream().filter(member -> member.name().equals(checkedName)).toList();
        if (matches.size() != 1) throw new IllegalStateException("No unique authenticated Array predicate: " + checkedName);
        return matches.getFirst().body();
    }

    private static final class Bodies {
        private static final List<Member> members = read();
    }

    private static List<Member> read() {
        try (var source = NativeArraySource.class.getResourceAsStream("library/" + ARRAY)) {
            if (source == null) throw new IOException("Missing " + ORIGIN);
            var bytes = source.readAllBytes();
            if (!DIGEST.equals(NativeNumbers.digest(bytes))) throw new IOException("Pinned source mismatch: " + ORIGIN);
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
                    for (var item : owner.getMembers()) {
                        if (!(item instanceof MethodTree method) || method.getParameters().size() != 1
                                || !method.getModifiers().getFlags().contains(Modifier.PUBLIC)
                                || method.getModifiers().getFlags().contains(Modifier.STATIC)
                                || method.getReturnType() == null || !method.getReturnType().toString().equals("Element")) continue;
                        var parameter = method.getParameters().getFirst();
                        if (!parameter.getType().toString().equals("Callable<? extends Boolean>") || method.getBody() == null) continue;
                        long begin = positions.getStartPosition(unit, method.getBody());
                        long end = positions.getEndPosition(unit, method.getBody());
                        var at = new Location(ORIGIN, Math.toIntExact(unit.getLineMap().getLineNumber(begin)),
                                Math.toIntExact(unit.getLineMap().getColumnNumber(begin)));
                        members.add(new Member(method.getName().toString(), new Body(parameter.getName().toString(),
                                text.substring(Math.toIntExact(begin), Math.toIntExact(end)), at)));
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
}
