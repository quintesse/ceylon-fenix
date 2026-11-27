package org.eclipse.ceylon.fenix.jvm;

import static org.eclipse.ceylon.fenix.jvm.JavaEmitter.quote;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageDescriptors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageDescriptors.Annotation;

/** Emits descriptor holders from checked source facts and binds the resulting classfiles. */
final class BinaryDescriptorProduct {
    static final String RECORD = "META-INF/ceylon-fenix/runtime-descriptor-holders.tsv";

    private static final String EMITTER =
            "jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/BinaryDescriptorProduct.java";
    private static final String METADATA = "org/eclipse/ceylon/compiler/java/metadata/";
    private static final Map<String, String> METADATA_CLASSES = Map.of(
            "Ceylon", "08dbe57d89f6ab3534d42fc638fd9ec6b1528531c25e6c68fa5f9ab32a19963a",
            "Module", "746aadd50d88d3e7cfb82f14cfaadbd3d2aae064940f84da94c3c40adab1d034",
            "Package", "55d89f05c5c54a13a02a046d71efc2926a50fc94a1ca7920bb761b9164a076ea",
            "Import", "08020bbe24751d237c9a4ad2d7a84f26cc08b82b6826e2b6e30c00f29519c8db");

    private record Holder(String role, String name, String binary, String path, String pin, String generated) {
        String entry() { return binary.replace('.', '/'); }
    }

    private final List<Holder> holders = new ArrayList<>();

    static BinaryDescriptorProduct stage(Path sources, List<Path> inputs, VerifiedLanguageDescriptors checked)
            throws IOException {
        var result = new BinaryDescriptorProduct();
        var module = checked.module();
        var dependency = module.jvmImport();
        result.emit(checked, "module", module.name(), "Module(name=" + quote(module.name())
                + ",version=" + quote(module.version()) + ",group=" + quote(module.group())
                + annotations(module.annotations(), true) + ",dependencies={@Import(name=" + quote(dependency.name())
                + ",version=" + quote(dependency.declaredVersion()) + ",nativeBackends="
                + literals(values(dependency.annotations(), "native")) + ")})");
        for (var pkg : checked.packages())
            result.emit(checked, "package", pkg.name(), "Package(name=" + quote(pkg.name())
                    + ",shared=" + pkg.shared() + annotations(pkg.annotations(), false) + ")");
        for (var holder : result.holders) {
            var output = sources.resolve(holder.entry() + ".java");
            Files.createDirectories(output.getParent());
            inputs.add(Files.writeString(output, holder.generated()));
        }
        return result;
    }

    private void emit(VerifiedLanguageDescriptors checked, String role, String name, String metadata) throws IOException {
        var holder = "$" + role + "_";
        var path = "language/src/" + name.replace('.', '/') + "/" + role + ".ceylon";
        var pin = checked.sourceDigests().get(path);
        if (pin == null) throw new IOException("Missing checked descriptor source: " + path);
        var generated = "package " + name + ";\n"
                + "import org.eclipse.ceylon.compiler.java.metadata.Ceylon;\n"
                + "import org.eclipse.ceylon.compiler.java.metadata.Import;\n"
                + "@Ceylon(major=8,minor=1)\n"
                + "@org.eclipse.ceylon.compiler.java.metadata." + metadata + "\n"
                + "final class " + holder + " { private " + holder + "() {} }\n";
        holders.add(new Holder(role, name, name + "." + holder, path, pin, generated));
    }

    void record(Path classes) throws IOException {
        for (var metadata : METADATA_CLASSES.entrySet()) {
            var entry = METADATA + metadata.getKey() + ".class";
            if (!metadata.getValue().equals(NativeNumbers.digest(Files.readAllBytes(classes.resolve(entry)))))
                throw new IOException("Unexpected descriptor metadata output: " + entry);
        }
        var out = new StringBuilder("role\tname\tsource\tsource_sha256\tbinary\tentry\tclass_sha256"
                + "\tgenerated_sha256\temitter\n");
        for (var holder : holders) {
            var entry = holder.entry() + ".class";
            var bytes = Files.readAllBytes(classes.resolve(entry));
            var model = ClassFile.of().parse(bytes);
            if (!holder.entry().equals(model.thisClass().asInternalName())
                    || !("$" + holder.role() + "_.java").equals(model.findAttribute(Attributes.sourceFile())
                            .orElseThrow().sourceFile().stringValue()))
                throw new IOException("Unexpected descriptor holder output: " + entry);
            out.append(String.join("\t", holder.role(), holder.name(), holder.path(), holder.pin(), holder.binary(),
                    entry, NativeNumbers.digest(bytes), NativeNumbers.digest(holder.generated().getBytes(StandardCharsets.UTF_8)),
                    EMITTER)).append('\n');
        }
        Files.writeString(classes.resolve(RECORD), out);
    }

    private static String annotations(List<Annotation> annotations, boolean module) {
        var out = new StringBuilder();
        for (var annotation : annotations) {
            var name = annotation.name();
            switch (name) {
                case "doc", "label", "license" -> {
                    if (module || name.equals("doc"))
                        out.append(',').append(name).append('=').append(quote(annotation.arguments().getFirst()));
                }
                case "by" -> out.append(",by=").append(literals(annotation.arguments()));
                default -> { /* language-only source annotations remain in the original record */ }
            }
        }
        return out.toString();
    }

    private static List<String> values(List<Annotation> annotations, String name) {
        return annotations.stream().filter(annotation -> annotation.name().equals(name)).findFirst()
                .orElseThrow().arguments();
    }

    private static String literals(List<String> values) {
        return "{" + String.join(",", values.stream().map(JavaEmitter::quote).toList()) + "}";
    }

}
