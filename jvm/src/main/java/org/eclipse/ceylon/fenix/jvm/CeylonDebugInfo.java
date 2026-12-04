package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.*;
import java.lang.classfile.attribute.SourceFileAttribute;
import java.lang.classfile.instruction.LineNumber;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Replaces javac's Java locations before either class-directory or JAR publication. */
final class CeylonDebugInfo {
    record Source(String fileName, Map<Integer, Integer> lines) {
        Source { lines = Map.copyOf(lines); }
    }

    static void rewrite(Path classes, Map<String, Source> sources) throws IOException {
        var classFile = ClassFile.of();
        try (var files = Files.walk(classes)) {
            for (var file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                var model = classFile.parse(Files.readAllBytes(file));
                String javaFile = model.findAttribute(Attributes.sourceFile()).orElseThrow().sourceFile().stringValue();
                String owner = model.thisClass().asInternalName();
                int slash = owner.lastIndexOf('/');
                // SourceFile, rather than splitting on '$', identifies the actual
                // compilation unit for members, local classes and anonymous callables.
                String key = owner.substring(0, slash + 1) + javaFile;
                Source source = sources.get(key);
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
                    else builder.with(element);
                };
                Files.write(file, classFile.transformClass(model,
                        location.andThen(ClassTransform.transformingMethodBodies(lines))));
            }
        }
    }
}
