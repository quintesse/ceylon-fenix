package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedRuntimeObjects.Source;

/** JVM ABI and provenance for the complete native language objects. */
final class RuntimeObjectProduct {
    static final String BINDINGS = "runtime-object-bindings.tsv";
    static final String PLATFORM = "runtime-platform-bindings.tsv";
    static final String SOURCE_MAP = "runtime-object-source-map.tsv";
    static final String OMISSIONS = """
            runtime and system documentation and annotations\tChecked source metadata is omitted from JVM classes
            runtime and system JS actuals\tOnly the original JVM implementation and shared members are emitted
            Other language module native objects\tprocess, language and operatingSystem remain outside this slice
            """;

    private RuntimeObjectProduct() {}

    static String descriptor(String property) {
        return switch (property) {
            case "type", "name", "version", "locale", "characterEncoding", "string" -> "()Ljava/lang/String;";
            case "maxFloatValue", "minFloatValue", "epsilon" -> "()D";
            case "integerSize", "integerAddressableSize", "minIntegerValue", "maxIntegerValue", "maxArraySize",
                    "maxExactIntegralFloat", "milliseconds", "nanoseconds", "timezoneOffset" -> "()J";
            default -> throw new IllegalArgumentException("Unknown runtime object property " + property);
        };
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        for (var source : Source.values()) {
            var owner = Class.forName(source.owner(), false, loader);
            if (!Modifier.isFinal(owner.getModifiers()) || owner.getDeclaredConstructors().length != 1
                    || !Modifier.isPrivate(owner.getDeclaredConstructor().getModifiers())
                    || Arrays.stream(owner.getDeclaredMethods()).filter(method -> Modifier.isPublic(method.getModifiers())).count()
                            != source.properties().size() + 1)
                throw new IllegalStateException("Unexpected runtime object ABI: " + source.owner());
            lookup.findStatic(owner, "get_", MethodType.methodType(owner));
            for (var property : source.properties())
                lookup.findVirtual(owner, SourceLibrarySymbols.getter(property),
                        MethodType.fromMethodDescriptorString(descriptor(property), loader));
        }
        var error = Class.forName(LanguageRuntime.INITIALIZATION_ERROR, false, loader);
        if (!error.getSuperclass().getName().equals(LanguageRuntime.ASSERTION_ERROR))
            throw new IllegalStateException("Unexpected shared initialization error superclass");
        lookup.findConstructor(error, MethodType.methodType(void.class, String.class));
    }

    static Map<String, String> records(VerifiedLanguageSlice checked, Map<String, JavaEmitter.Output> output) {
        var bindings = new StringBuilder("source\tsha256\tdeclaration\tbackend\tstorage\towner\tmember\tdescriptor\tline\tcolumn\n");
        var platform = new StringBuilder("source\tproperty\tline\tcolumn\tjdk-owner\tjdk-member\tjdk-descriptor\tkind\n");
        var map = new StringBuilder("owner\tgenerated-line\tsource\tline\tcolumn\n");
        for (var source : Source.values()) {
            var object = checked.runtimeObjects().stream().filter(unit -> unit.unit().sourceName().equals(source.path()))
                    .findFirst().orElseThrow();
            var identifier = object.implementation().getIdentifier().getToken();
            bindings.append(row(source.upstream(), source.digest(), source.declaration(), "jvm", "first-access",
                    source.owner(), "get_", "()L" + source.owner().replace('.', '/') + ";", identifier.getLine(),
                    identifier.getCharPositionInLine() + 1));
            for (var property : object.properties()) {
                var name = property.getDeclarationModel().getName();
                var specifier = property.getSpecifierOrInitializerExpression();
                var token = property.getIdentifier().getToken();
                bindings.append(row(source.upstream(), source.digest(), source.declaration() + "." + name,
                        property.getDeclarationModel().isNativeImplementation() ? "jvm" : "shared",
                        specifier instanceof Tree.LazySpecifierExpression ? "computed" : "stored", source.owner(),
                        SourceLibrarySymbols.getter(name), descriptor(name), token.getLine(), token.getCharPositionInLine() + 1));
                specifier.visit(new Visitor() {
                    @Override public void visit(Tree.StaticMemberOrTypeExpression expression) {
                        var target = object.platform().get(expression.getDeclaration());
                        if (target != null) {
                            var key = target.key();
                            var at = expression.getIdentifier().getToken();
                            platform.append(row(source.upstream(), name, at.getLine(), at.getCharPositionInLine() + 1,
                                    key.owner(), key.name(), key.descriptor(), target.field() ? "field"
                                            : target.property() ? "bean" : target.isStatic() ? "static" : "virtual"));
                        }
                        super.visit(expression);
                    }
                });
            }
        }
        output.forEach((owner, unit) -> unit.sourceMap().lines().forEach(line -> map.append(owner).append('\t').append(line).append('\n')));
        return Map.of(BINDINGS, bindings.toString(), PLATFORM, platform.toString(), SOURCE_MAP, map.toString());
    }

    private static String row(Object... columns) {
        return String.join("\t", Arrays.stream(columns).map(Object::toString).toList()) + "\n";
    }
}
