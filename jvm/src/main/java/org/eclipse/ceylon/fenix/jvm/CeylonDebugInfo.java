package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.*;
import java.lang.classfile.attribute.SourceFileAttribute;
import java.lang.classfile.instruction.LineNumber;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.AccessFlag;
import java.util.Map;
import java.util.Set;

/** Replaces javac's Java locations before either class-directory or JAR publication. */
final class CeylonDebugInfo {
    record Source(String fileName, Map<Integer, Integer> lines, Map<Integer, String> syntheticMethods) {
        Source { lines = Map.copyOf(lines); syntheticMethods = Map.copyOf(syntheticMethods); }
    }

    static void rewrite(Path classes, Map<String, Source> sources) throws IOException {
        try (var files = Files.walk(classes)) {
            for (var file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                Files.write(file, rewrite(Files.readAllBytes(file), sources));
            }
        }
    }

    static byte[] rewrite(byte[] bytes, Map<String, Source> sources) {
        return rewrite(bytes, sources, Set.of());
    }

    static byte[] rewrite(byte[] bytes, Map<String, Source> sources, Set<String> nativeUnits) {
        var classFile = ClassFile.of();
        var model = classFile.parse(bytes);
        if (model.thisClass().asInternalName().equals("module-info")) return bytes;
        String javaFile = model.findAttribute(Attributes.sourceFile()).orElseThrow().sourceFile().stringValue();
        String owner = model.thisClass().asInternalName();
        int slash = owner.lastIndexOf('/');
        // SourceFile, rather than splitting on '$', identifies the actual
        // compilation unit for members, local classes and anonymous callables.
        String key = owner.substring(0, slash + 1) + javaFile;
        Source source = sources.get(key);
        // Native Java owns its existing source/line tables, including nested
        // and anonymous classes. Missing generated Ceylon maps still fail.
        if (source == null && nativeUnits.contains(key)) return bytes;
        if (source == null) throw new IllegalStateException("No Ceylon source map for " + key);
        CodeTransform lines = (builder, element) -> {
            if (element instanceof LineNumber line) {
                Integer mapped = source.lines().get(line.line());
                // JVM line numbers are unsigned shorts. Zero is the unknown
                // location; never leak a generated Java line as a Ceylon line.
                builder.lineNumber(mapped != null && mapped <= 65535 ? mapped : 0);
            } else builder.with(element);
        };
        ClassTransform location = (builder, element) -> {
            if (element instanceof SourceFileAttribute) builder.with(SourceFileAttribute.of(source.fileName()));
            else if (element instanceof MethodModel method) {
                // Only explicitly tagged private lowering helpers qualify.
                // Match javac locations before translating their line table;
                // nested owners may legitimately reuse the same method name.
                boolean synthetic = method.flags().has(AccessFlag.PRIVATE) && method.code()
                        .flatMap(code -> code.findAttribute(Attributes.lineNumberTable()))
                        .stream().flatMap(table -> table.lineNumbers().stream())
                        .anyMatch(line -> method.methodName().stringValue().equals(source.syntheticMethods().get(line.lineNumber())));
                MethodTransform flags = (mb, me) -> {
                    if (synthetic && me instanceof AccessFlags access)
                        mb.withFlags(access.flagsMask() | ClassFile.ACC_SYNTHETIC);
                    else mb.with(me);
                };
                builder.transformMethod(method, flags.andThen(MethodTransform.transformingCode(lines)));
            }
            else builder.with(element);
        };
        return classFile.transformClass(model, location);
    }
}
