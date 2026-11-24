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
    public record Request(Key key, boolean isStatic, boolean beanProperty) {}

    public record Member(Key key, String ceylonName, boolean isStatic, boolean field, boolean property,
                         List<String> parameterTypes, String resultType) {
        public Member { parameterTypes = List.copyOf(parameterTypes); }
    }

    private PlatformJavaMembers() {}

    public static Map<Key, Member> resolve(List<Key> keys) throws IOException {
        return resolveRequests(keys.stream().map(key -> new Request(key, true, false)).toList());
    }

    public static Map<Key, Member> resolveRequests(List<Request> requests) throws IOException {
        return JavaSymbolReader.analyze(List.of(), (task, diagnostics) -> {
            if (diagnostics.getDiagnostics().stream().anyMatch(d -> d.getKind() == Diagnostic.Kind.ERROR))
                throw new IllegalStateException("Cannot read JDK 25 platform symbols: " + diagnostics.getDiagnostics());
            var elements = task.getElements();
            var types = task.getTypes();
            var javaBase = elements.getModuleElement("java.base");
            var members = new HashMap<Key, Member>();
            for (var request : requests) {
                var key = request.key();
                var owner = elements.getTypeElement(javaBase, key.owner());
                if (owner == null || !owner.getModifiers().contains(Modifier.PUBLIC)
                        || !elements.getBinaryName(owner).contentEquals(key.owner())) continue;
                for (var declaration : owner.getEnclosedElements()) {
                    var modifiers = declaration.getModifiers();
                    if (!declaration.getSimpleName().contentEquals(key.name()) || !modifiers.contains(Modifier.PUBLIC)
                            || modifiers.contains(Modifier.STATIC) != request.isStatic()) continue;
                    var member = member(request, declaration, types, elements);
                    if (member != null) members.put(key, member);
                }
            }
            return Map.copyOf(members);
        });
    }

    private static Member member(Request request, Element declaration, Types types, Elements elements) {
        var key = request.key();
        if (declaration instanceof ExecutableElement method && method.getKind() == ElementKind.METHOD
                && method.getTypeParameters().isEmpty() && method.getThrownTypes().isEmpty() && !method.isVarArgs()
                && key.descriptor().equals(JavaSymbolReader.descriptor(method, types, elements))) {
            var result = JavaSymbolReader.descriptor(method.getReturnType(), types, elements);
            var parameters = method.getParameters().stream()
                    .map(p -> JavaSymbolReader.descriptor(p.asType(), types, elements)).toList();
            var name = key.name();
            if (request.beanProperty()) {
                if (!name.matches("get[A-Z].*") || !parameters.isEmpty() || result.equals("V")) return null;
                name = Character.toLowerCase(name.charAt(3)) + name.substring(4);
            }
            return new Member(key, name, request.isStatic(), false, request.beanProperty(), parameters, result);
        }
        if (declaration instanceof VariableElement field && field.getKind() == ElementKind.FIELD
                && field.getModifiers().contains(Modifier.FINAL) && !request.beanProperty()
                && key.descriptor().equals(JavaSymbolReader.descriptor(field.asType(), types, elements)))
            return new Member(key, lowerCamel(key.name()), request.isStatic(), true, true, List.of(), key.descriptor());
        return null;
    }

    private static String lowerCamel(String name) {
        var words = name.toLowerCase(Locale.ROOT).split("_");
        var result = new StringBuilder(words[0]);
        for (int i = 1; i < words.length; i++)
            result.append(Character.toUpperCase(words[i].charAt(0))).append(words[i].substring(1));
        return result.toString();
    }
}
