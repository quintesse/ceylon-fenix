package org.eclipse.ceylon.fenix.interop;

import java.io.IOException;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;

/** Detached symbols from the JDK 25 java.base module for the trusted library build. */
public final class PlatformJavaMembers {
    public record Key(String owner, String name, String descriptor) {}
    public record Member(Key key, String ceylonName) {}

    private PlatformJavaMembers() {}

    public static Map<Key, Member> resolve(List<Key> keys) throws IOException {
        return JavaSymbolReader.analyze(List.of(), (task, diagnostics) -> {
            if (diagnostics.getDiagnostics().stream().anyMatch(d -> d.getKind() == Diagnostic.Kind.ERROR))
                throw new IllegalStateException("Cannot read JDK 25 platform symbols: " + diagnostics.getDiagnostics());
            var elements = task.getElements();
            var types = task.getTypes();
            var javaBase = elements.getModuleElement("java.base");
            var members = new HashMap<Key, Member>();
            for (var key : keys) {
                var owner = elements.getTypeElement(javaBase, key.owner());
                if (owner == null || !owner.getModifiers().contains(Modifier.PUBLIC)
                        || !elements.getBinaryName(owner).contentEquals(key.owner())) continue;
                for (var declaration : owner.getEnclosedElements()) {
                    if (!declaration.getSimpleName().contentEquals(key.name())
                            || !declaration.getModifiers().containsAll(Set.of(Modifier.PUBLIC, Modifier.STATIC))) continue;
                    var member = signature(declaration, types, elements, javaBase);
                    if (key.equals(member)) {
                        var name = declaration.getKind() == ElementKind.FIELD ? lowerCamel(member.name()) : member.name();
                        members.put(member, new Member(member, name));
                    }
                }
            }
            return Map.copyOf(members);
        });
    }

    private static Key signature(Element member, Types types, Elements elements, ModuleElement platform) {
        var owner = elements.getBinaryName((TypeElement) member.getEnclosingElement()).toString();
        var name = member.getSimpleName().toString();
        var object = elements.getTypeElement(platform, "java.lang.Object");
        if (member instanceof ExecutableElement method && method.getKind() == ElementKind.METHOD
                && method.getTypeParameters().isEmpty() && method.getThrownTypes().isEmpty()
                && !method.isVarArgs() && method.getParameters().size() == 1
                && types.isSameType(method.getParameters().getFirst().asType(), object.asType()))
            return new Key(owner, name, "(Ljava/lang/Object;)" + primitive(method.getReturnType().getKind()));
        if (member instanceof VariableElement field && field.getKind() == ElementKind.FIELD
                && field.getModifiers().contains(Modifier.FINAL))
            return new Key(owner, name, primitive(field.asType().getKind()));
        return null;
    }

    private static String primitive(javax.lang.model.type.TypeKind kind) {
        return switch (kind) {
            case INT -> "I";
            case DOUBLE -> "D";
            default -> "";
        };
    }

    private static String lowerCamel(String name) {
        var words = name.toLowerCase(Locale.ROOT).split("_");
        var result = new StringBuilder(words[0]);
        for (int i = 1; i < words.length; i++)
            result.append(Character.toUpperCase(words[i].charAt(0))).append(words[i].substring(1));
        return result.toString();
    }
}
